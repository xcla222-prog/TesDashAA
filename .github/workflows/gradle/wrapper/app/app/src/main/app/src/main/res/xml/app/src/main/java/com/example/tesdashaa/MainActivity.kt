패키지 com.example.tesdashaa

안드로이드 가져오기.매니페스트
Android.content 가져오기.의도
가져오기 android.content.pm .패키지 관리자
Android.os 가져오기.빌드
Android.os 가져오기.번들
안드로이드 가져오기.위젯.텍스트 보기
Androidx.activity 가져오기.result.계약.활동 결과 계약
Androidx.appcat.app 가져오기.앱컴뱃액티비티
Androidx.core.content 가져오기.상황 비교

클래스 주요 활동: AppCompatActivity() {

 비공개 lateinit var 상태보기: 텍스트 보기

 비공개 승인 권한Launcher = registerForActivityResult(
 활동 결과 계약.다중 권한 요청()
 ) { 결과 ->
 val allGranted = result.val.val.모두 {그것}
 만약 (모두 승인된) {
 원격 서비스 시작
 } 그 외 {
 statusView.text = "BLE 권한이 거부되어 스캔할 수 없습니다.\n설정 > 앱 > TesDash AA > 권한에서 허용해 주세요."
 }
 }

 Create(저장된 InstanceState: 번들?) {에서 재미를 재정의합니다
 super.onCreate(저장된 인스턴스 상태)

 상태 보기 = 텍스트 보기(이것).적용 {
 텍스트 = "TesDash AA BLE 서비스 준비 중..."
 텍스트 크기 = 16f
 세트패딩(48, 64, 48, 48)
 }
 setContentView(상태 보기)

 권한 및 시작 확인()
 }

 개인적인 재미 확인PermissionsAndStart() {
 val requiredPermissions = mutableListOf<String>().apply {
 만약 (구축).버전.SDK_INT >= 빌드.버전_CODES.S) {
 추가(매니페스트.허가).블루투스_SCAN)
 추가(매니페스트.허가).블루투스_커넥트)
 } 그 외 {
 추가(매니페스트.허가).액세스_파인_위치)
 }
 }

 val 누락 = 필요한 권한.필터 {
 문맥 경쟁.SelfPermission(이것, 저것)!= PackageManager를 확인합니다.허가_부여됨
 }

 만약 (missing.isEmpty()) {
 원격 서비스 시작
 } 그 외 {
 권한Launcher.launch(missing.toTypedArray())
 }
 }

 프라이빗 펀 스타트원격 측정 서비스() {
 val 의도 = 의도(이, BleTelemetryService::class.java)
 ContextCompat.startForgroundService(이, 의도)
 statusView.text = "BLE 텔레메트리 서비스 실행 중.\n\n1. Android Auto 개발자 설정에서 '알 수 없는 출처' 활성화\n2. 안드로이드 오토 모니터에서 TesDash AA 실행"
 }
}
