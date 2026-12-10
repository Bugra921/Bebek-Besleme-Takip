# Katkıda Bulunma Rehberi

Bu projeye katkıda bulunmak istediğiniz için teşekkürler!

## Nasıl Katkıda Bulunabilirsiniz?

1. Projeyi kendi hesabınıza **Fork** edin.
2. Yeni bir dal (branch) oluşturun:
   ```bash
   git checkout -b feat/yeni-ozellik
   ```
   veya hata düzeltmesi için:
   ```bash
   git checkout -b fix/hata-aciklamasi
   ```
3. Değişikliklerinizi yapın ve Kotlin resmi kod stiline (`kotlin.code.style=official`) uyun.
4. Testlerin ve derlemenin sorunsuz geçtiğini doğrulayın:
   ```bash
   ./gradlew testDebugUnitTest assembleDebug
   ```
5. Anlaşılır bir commit mesajıyla değişikliklerinizi kaydedin (ör. `feat: aşı hatırlatıcı saat seçimi eklendi`, `fix: karanlık mod rozet kontrastı düzeltildi`).
6. Dalınızı push edin ve bir **Pull Request** açın.

## Hata Bildirimi ve Özellik İsteği

- Yeni bir hata bildirirken cihaz modeli, Android sürümü ve hatayı yeniden üretme adımlarını ekleyin.
- Yeni bir özellik önerirken ebeveyn kullanım senaryosunu kısaca açıklayın.
