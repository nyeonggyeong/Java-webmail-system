/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package deu.cse.spring_webmail.model;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/*
 * * @author suk22
 */
@ExtendWith(MockitoExtension.class)
class AddressBookAgentTest {

    @Mock
    private JdbcTemplate jdbcTemplate;

    @InjectMocks
    private AddressBookAgent addressBookAgent;

    private AddressBookDto validDto;

    @BeforeEach
    void setUp() {
        // 공통 테스트용 주소록 DTO 객체 초기화 및 데이터 바인딩
        validDto = new AddressBookDto();
        validDto.setUserid("testUser");
        validDto.setName("홍길동");
        validDto.setEmail("hong@test.com");
        validDto.setPhone("010-1234-5678");
    }

    @Test
    @DisplayName("주소록 등록 성공: 유효한 데이터 입력 시 DB에 저장되고 true 반환")
    void addAddress_Success() {
        // Given: 영속성 레이어의 update 질의가 정상 성공(1 행 반영)함을 모킹
        when(jdbcTemplate.update(anyString(),
                eq(validDto.getUserid()),
                eq(validDto.getName()),
                eq(validDto.getEmail()),
                eq(validDto.getPhone())))
                .thenReturn(1);

        // When: 주소록 등록 서비스 로직 구동
        boolean result = addressBookAgent.addAddress(validDto);

        // Then: 반환값 검증 및 가상 mock 객체의 행위(호출 횟수 1회) 검증
        assertThat(result).isTrue();
        verify(jdbcTemplate, times(1)).update(anyString(),
                eq(validDto.getUserid()),
                eq(validDto.getName()),
                eq(validDto.getEmail()),
                eq(validDto.getPhone()));
    }

    @Test
    @DisplayName("주소록 등록 실패: DB 저장 중 예외 발생 시 서버가 죽지 않고 false 반환")
    void addAddress_Fail_DbException() {
        // Given: 런타임 데이터베이스 연결 예외 상황 강제 주입
        when(jdbcTemplate.update(anyString(), any(), any(), any(), any()))
                .thenThrow(new RuntimeException("DB 연결 오류"));

        // When
        boolean result = addressBookAgent.addAddress(validDto);

        // Then: 예외 은폐 및 우아한 장애 복구(false 반환) 수행 여부 확인
        assertThat(result).isFalse();
    }

    @Test
    @DisplayName("주소록 등록 실패: DB 저장 결과가 0일 때 false 반환 (경계값 분석)")
    void addAddress_Fail_ZeroAffectedRows() {
        // Given: 데이터베이스에 반영된 행의 수가 0일 때의 하한 경계값 모킹
        when(jdbcTemplate.update(anyString(), any(), any(), any(), any()))
                .thenReturn(0);

        // When
        boolean result = addressBookAgent.addAddress(validDto);

        // Then
        assertThat(result).isFalse();
    }

    @Test
    @DisplayName("주소록 조회 성공: 등록된 주소록 목록이 정상적으로 반환되어야 한다")
    @SuppressWarnings("unchecked")
    void getAddressList_Success() {
        // Given: 다중 데이터 조회를 위한 모의 데이터 세트 구성
        AddressBookDto dto1 = new AddressBookDto();
        dto1.setId(1);
        dto1.setUserid("testUser");
        dto1.setName("홍길동");
        dto1.setEmail("hong@test.com");
        dto1.setPhone("010-1234-5678");

        AddressBookDto dto2 = new AddressBookDto();
        dto2.setId(2);
        dto2.setUserid("testUser");
        dto2.setName("김철수");
        dto2.setEmail("kim@test.com");
        dto2.setPhone("010-9876-5432");

        // RowMapper 인자 형식의 모호성을 차단하기 위해 명시적 제네릭 매칭 적용
        when(jdbcTemplate.query(anyString(), any(RowMapper.class), eq("testUser")))
                .thenReturn(List.of(dto1, dto2));

        // When
        List<AddressBookDto> result = addressBookAgent.getAddressList("testUser");

        // Then: 리스트 사이즈 및 인덱스별 도메인 속성 일치성 정밀 검증
        assertThat(result).hasSize(2);
        assertThat(result.get(0).getName()).isEqualTo("홍길동");
        assertThat(result.get(1).getName()).isEqualTo("김철수");
    }

    @Test
    @DisplayName("주소록 조회 성공: 등록된 주소록이 없을 때 빈 리스트 반환 (경계값 분석)")
    @SuppressWarnings("unchecked")
    void getAddressList_Empty() {
        // Given: 데이터가 부재하는 데이터베이스 하한 경계 상황 설정
        when(jdbcTemplate.query(anyString(), any(RowMapper.class), eq("testUser")))
                .thenReturn(List.of());

        // When
        List<AddressBookDto> result = addressBookAgent.getAddressList("testUser");

        // Then: Null 참조로 인한 시스템 다운 방지 및 빈 컬렉션 보장 검증
        assertThat(result).isNotNull();
        assertThat(result).isEmpty();
    }

    @Test
    @DisplayName("주소록 조회 실패: DB 조회 중 예외 발생 시 빈 리스트 반환 (안전한 실패 처리)")
    @SuppressWarnings("unchecked")
    void getAddressList_Fail_DbException() {
        // Given
        when(jdbcTemplate.query(anyString(), any(RowMapper.class), eq("testUser")))
                .thenThrow(new RuntimeException("DB 연결 오류"));

        // When
        List<AddressBookDto> result = addressBookAgent.getAddressList("testUser");

        // Then
        assertThat(result).isNotNull();
        assertThat(result).isEmpty();
    }

    @Test
    @DisplayName("주소록 삭제 성공: 본인 소유의 주소록 항목이 정상적으로 삭제되어야 한다")
    void deleteAddress_Success() {
        // Given: 요청 식별자와 세션 계정이 일치하는 정상 조건 매핑
        when(jdbcTemplate.update(anyString(), eq(1), eq("testUser")))
                .thenReturn(1);

        // When
        boolean result = addressBookAgent.deleteAddress(1, "testUser");

        // Then
        assertThat(result).isTrue();
    }

    @Test
    @DisplayName("주소록 삭제 실패: 다른 사용자의 주소록은 삭제되지 않아야 한다 (보안 검증)")
    void deleteAddress_Fail_WrongUser() {
        // Given: 타인의 소유 권한 ID 및 세션 불일치 조건 강제 유발 (보안 강건성 검증)
        when(jdbcTemplate.update(anyString(), eq(1), eq("anotherUser")))
                .thenReturn(0);

        // When
        boolean result = addressBookAgent.deleteAddress(1, "anotherUser");

        // Then
        assertThat(result).isFalse();
    }

    @Test
    @DisplayName("주소록 삭제 실패: DB 삭제 중 예외 발생 시 서버가 죽지 않고 false 반환")
    void deleteAddress_Fail_DbException() {
        // Given
        when(jdbcTemplate.update(anyString(), anyInt(), anyString()))
                .thenThrow(new RuntimeException("DB 연결 오류"));

        // When
        boolean result = addressBookAgent.deleteAddress(1, "testUser");

        // Then
        assertThat(result).isFalse();
    }
}