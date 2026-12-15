# TesDash AA (Android Auto 대시보드 프로젝트)

이 압축 파일에는 Android Studio에서 바로 열거나 GitHub Actions로 자동 빌드할 수 있는 전체 프로젝트 코드와 `.github/workflows/build-apk.yml` 워크플로우가 포함되어 있습니다.

## 방법 A: GitHub Actions로 폰에서 바로 APK 받기 (Android Studio 설치 불필요)
1. GitHub에서 새 저장소(Repository)를 만듭니다.
2. 이 압축을 푼 모든 파일과 폴더(`.github` 숨김 폴더 포함)를 저장소에 업로드합니다.
3. 저장소 상단 **Actions** 탭에서 **Build TesDash AA APK** 워크플로우가 완료되면 하단 **Artifacts**의 `TesDashAA-debug-apk`를 눌러 다운로드합니다.
4. 압축을 풀고 `app-debug.apk`를 설치합니다.

## 방법 B: Android Studio에서 직접 빌드
1. Android Studio에서 `TesDashAA` 폴더를 엽니다.
2. **Build > Build Bundle(s) / APK(s) > Build APK(s)**를 실행하면 `app/build/outputs/apk/debug/app-debug.apk`가 생성됩니다.
