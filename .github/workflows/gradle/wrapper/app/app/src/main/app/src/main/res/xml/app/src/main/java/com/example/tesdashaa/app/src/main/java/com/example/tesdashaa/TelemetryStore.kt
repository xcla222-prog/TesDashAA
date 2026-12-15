패키지 com.example.tesdashaa

kotlinx.coroutines.flow 가져오기.뮤터블스테이트플로우
kotlinx.coroutines.flow 가져오기.스테이트플로우
kotlinx.coroutines.flow.asStateFlow 가져오기

데이터 클래스 TelemetryState(
 ValisConnected: 부울 = 거짓,
 발 상태텍스트: 문자열 = "BLE 대기 중",
 발 속도 Kmh: Int = 0,
 밸브 배터리 비율: Int = 0
)

객체 텔레메트리 스토어 {
 개인 val _state = MutableStateFlow(TelemetryState())
 발 상태: 스테이트플로우<TelemetryState> = _state.asStateFlow()

 재미있는 업데이트 상태(상태)텍스트: 문자열, isConnected: 부울 = _state.value.isConnected) {
 _state.value = _state.value.copy(
 isConnected = isConnected,
 상황텍스트 = 상태텍스트
 )
 }

 재미있는 updateValues (speedKmh: Int? = null, batteryPercent: Int? = null) {
 유효 전류 = _state.value
 _state.value = current.copy(
 speedKmh = speedKmh ?: current.speedKmh,
 배터리 비율 = 배터리 비율 ?: 현재.배터리 비율
 )
 }
}
