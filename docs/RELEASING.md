# ملاحظات المطوّر — ذِكْر

هذا الملف للتفاصيل التقنية الخاصة بصيانة المشروع ونشر الإصدارات. صفحة المشروع الرئيسية (`README.md`) موجّهة للمستخدم النهائي.

## التحديث التلقائي — كيف تنشر إصدارًا جديدًا

التطبيق يقرأ آخر إصدار من المستودع `Mahmoudamier/dhikr` عبر:

```
https://api.github.com/repos/Mahmoudamier/dhikr/releases/latest
```

ويقارن `versionName` في التطبيق مع `tag_name` لآخر إصدار على GitHub. لنشر تحديث:

1. ارفع رقم الإصدار في `app/build.gradle.kts` (`versionCode` و`versionName`) ثم ابنِ نسخة الإصدار:
   ```bash
   ./gradlew :app:assembleRelease
   ```
2. من صفحة **Releases** اضغط **Draft a new release**:
   - **Tag**: مثل `v1.0.2` (يجب أن يكون أكبر من إصدار التطبيق الحالي).
   - أرفق الـ APK بنفس الاسم **`Dhikr-release.apk`** في كل إصدار — هذا ما يُبقي زر التحميل المباشر (`releases/latest/download/Dhikr-release.apk`) صالحًا دائمًا، ويتعرّف عليه التطبيق لأنه يحتوي كلمة `release`. (إن رفعت الاسم بالنسخة مثل `Dhikr-v1.0.2-release.apk` فسيعمل التحديث التلقائي أيضًا، لكن زر التحميل المباشر في README سيتوقف عن العمل.)
   - اكتب ملاحظات الإصدار في خانة الوصف — تظهر للمستخدم تحت «ما الجديد».
   - لا تضع علامة **Pre-release** ولا تحفظه كمسودة.
3. اضغط **Publish release**. خلال ساعة كحد أقصى (أو فورًا عند الضغط على «التحقق من التحديثات») سيظهر التحديث لكل المستخدمين.

### ⚠️ ملاحظة مهمة عن التوقيع

النسخ الموزّعة موقّعة بمفتاح التصحيح (debug keystore) الخاص بجهاز التطوير حتى تقبل التحديثات فوق بعضها:

- ابنِ كل الإصدارات المستقبلية من نفس الجهاز/نفس ملف `~/.android/debug.keystore`.
- إذا بُني إصدار لاحق بمفتاح مختلف سيرفض أندرويد تثبيته فوق النسخة القديمة (سيطلب إزالة النسخة القديمة أولًا).
- للحصول على توقيع إنتاجي ثابت، أنشئ keystore خاصًا بك واستخدمه في `signingConfigs` ثم احتفظ به في مكان آمن.

## البناء والاختبار

```bash
# نسخة التطوير
./gradlew :app:assembleDebug

# نسخة الإصدار الموزّعة
./gradlew :app:assembleRelease

# اختبارات الوحدة (JVM)
./gradlew :app:testDebugUnitTest

# الاختبارات على جهاز/محاكي
./gradlew :app:connectedDebugAndroidTest
```

ملفات الـ APK تظهر في `app/build/outputs/apk/debug/` و`app/build/outputs/apk/release/`.

> المشروع موجود في `C:\Users\mahmo\Documents\New folder`، ومن هذا المسار تُشغَّل الأوامر:
> `java -Xmx64m -Duser.dir="C:\Users\mahmo\Documents\New folder" -cp gradle/wrapper/gradle-wrapper.jar org.gradle.wrapper.GradleWrapperMain :app:assembleRelease`
> (المسار الجديد إنجليزي، فلا تظهر مشكلة الحروف العربية القديمة؛ هذه الصيغة تصلح أيضًا كحل احتياطي.)

**الاختبارات:** ٢١ اختبار وحدة (الأرقام العربية، التاريخ الهجري، مقارنة الإصدارات وتحليل استجابة GitHub) و٥٢ اختبار جهاز (قاعدة البيانات، الواجهة، الودجات، مولّد بطاقة المشاركة وحفظها، مدير التحديث ضد خادم HTTP محلي، وحوارا المشاركة والتحديث).

## البنية

| المسار | الوظيفة |
| --- | --- |
| `data/` | Room (الجلسات + العداد الحالي) وDataStore (الإعدادات) |
| `ui/` | شاشات Compose (المسبحة، السجل، التفاصيل، الثيمات، الإعدادات) |
| `widget/` | ودجات الشاشة الرئيسية |
| `share/` | رسم بطاقة الإنجاز ومشاركتها/حفظها |
| `update/` | فحص إصدارات GitHub، التنزيل، والتثبيت |
| `util/` | الأرقام العربية، التاريخ الهجري، الاهتزاز، الصوت |

**التقنيات:** Kotlin 2.0 · Jetpack Compose (Material 3) · Room (KSP) · DataStore · Navigation Compose · Coroutines/StateFlow · AGP 8.7 · minSdk 26 · targetSdk 35.
