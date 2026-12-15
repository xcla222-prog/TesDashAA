플러그인 {
 ID ("com.android.애플리케이션")
 id ("org.jetbrains.코틀린.안드로이드
}

안드로이드 {
 네임스페이스 = "com.example.tesdashaa"
 compleSdk = 34

 defaultConfig {
 applicationId = "com.example.tesdashaa"
 minSdk = 26
 targetSdk = 34
 버전 코드 = 1
 버전 이름 = "1.0"
 }

 빌드 유형 {
 릴리스 {
 isMinifyEnabled = false
 }
 }

 컴파일 옵션 {
 소스 호환성 = JavaVersion.버전_17
 타겟 호환성 = JavaVersion.버전_17
 }

 코틀린 옵션 {
 jvmTarget = "17"
 }
}

의존성 {
 구현 ("androidx.core:core-core:core-ktx:1.13.1")
 구현 ("androidx.appcat:appcat:1.7.0")
 구현 ("com.google.android.material:material:1.12.0")
 구현 ("org.jetbrains.코틀링스: kot-코루틴스-android:1.8.1인치)

 val carAppVersion = "1.4.0"
 구현("안드로이드엑스.car.app:app:$carAppVersion")
 구현("안드로이드x.car.app:app-projected:$carAppVersion")
}
