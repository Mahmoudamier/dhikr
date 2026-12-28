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
   - اكتب ملاحظات الإصدار في خانة الوصف — تظهر للمستخدم تحت «ما الجديد». **اكتبها نصًا عاديًا بدون HTML أو Markdown** (لا `#` ولا `**` ولا صور شارات): التطبيق يعرض النص كما هو، واستخدم `•` للنقاط. (التطبيق ينظّف وسوم HTML تلقائيًا منذ 1.0.2 لكن الأفضل تجنّبها أصلًا.)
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

**الاختبارات:** ٦٧ اختبار وحدة (الأرقام العربية وتنسيق الوقت، التاريخ الهجري، مقارنة الإصدارات وتنظيف ملاحظات الإصدار وملخّصها في ٥ نقاط قصيرة، تحليل استجابة GitHub، حدّ تكبير الخط، سلامة كتالوج الأذكار الثلاثة وقواعده، المناسبات الهجرية وعدّادها التنازلي، جدولة التذكيرات ونصوصها، ومحتوى الودجات: ورد اليوم وأسماء الأيام وصيغة عدد الجلسات) و١٢٥ اختبار جهاز (قاعدة البيانات بما فيها ربط الذكر بالهدف والأذكار بلا عدد ومسح السجل وإجماليات العمر والتراجع «−»، الواجهة وتمركز الرئيسية، صفحة الأذكار والأقسام الثلاثة والنسخ والمشاركة والمصدر، صفحة السجل ومسحه، التذكيرات: الجدولة والإشعارات وفتح الورد من الإشعار وإعداداتها وإذنها، الودجات الثمانية: العنوان والتقدّم والحبّات وورد اليوم صباحًا ومساءً والتاريخ الهجري والمناسبة واليوم والحصيلة وصيغة الجلسات والاختصارات وحدّ الخط، معرض صور الودجات، مولّد بطاقة المشاركة: الارتفاع على قد المحتوى وعدم تكرار «ذِكْر» وتذييل رابط التحميل، مدير التحديث، حوارا المشاركة والتحديث وملخّص ملاحظاته، صفحة الإعدادات: سطر المناسبة وقسم «تواصل معنا» ومنتقي الهدف الافتراضي والثيمات العشرة، وحدّ الخطوط). اختبار إذن الإشعارات (`ReminderPermissionTest`) يحتاج تثبيتًا نظيفًا بدون الإذن، لذلك يُشغَّل وحده عند الحاجة؛ في الجولة الكاملة يُتخطّى إن كان الإذن ممنوحًا من اختبار سابق (آخر جولة: ٦٧/٦٧ وحدة، و١٢٤ ناجح + ١ متخطّى ثم نجح منفردًا = ١٢٥/١٢٥).

## الأذكار المتنوعة والنسخ والمشاركة (من إصدار 1.2.0)

- **مكتبة «أذكار متنوعة»:** `data/AdhkarMisc.kt` (٢٧ ذكرًا بمعرّفات `misc:1..27`، تُدمج في `AdhkarCatalog.misc`) منفصلة عن الواجهة. قواعد الإضافة (يفحصها `AdhkarCatalogTest`):
  - لا يُضاف إلا ما ثبت **صحيحًا أو حسنًا**، والنص **حرفي مشكول** كما في المصدر، والفضل لا يُذكر إلا إذا ورد في حديث ثابت، ومع العدد إن ورد به تحديد وإلا `OPEN` («بدون عدد محدد») مع `countLabel`.
  - كل ذكر له: `meaning` و`virtue` و`occasion` (الوقت/المناسبة، ولا يكون فارغًا) و`source` (الكتاب ورقمه) و`sourceUrl` (رابط مباشر على `sunnah.com/<book>:<number>` حتى للأذكار القرآنية يُربط بحديث فضلها أو بموضعها في السنة) و`grade` يبدأ بـ «صحيح» أو «حسن» (وتُذكر ملاحظات التخصيص/الخلاف اللفظي بعده).
  - `AdhkarPeriod.MISCELLANEOUS` ثالث التبويبات (الصباح ثم المساء ثم المتنوعة)، أيقونته `CollectionsBookmark` (من 1.2.1). أهدافه في المنتقي هي الأذكار ذات العدد المحدد فقط؛ أما بلا عدد فيُبدأ بها بهدف `null` وتُعدّ بلا توقف.
- **النسخ والمشاركة داخل البطاقة:** زرّا «نسخ الذكر» (الحافظة مع التشكيل + رسالة «تم نسخ الذكر») و«مشاركة الذكر» (`ACTION_SEND` عبر `Intent.createChooser` بنص `AdhkarItem.shareText()`: العنوان، النص، الفضل، الوقت، المصدر، الدرجة). لا وجود لهما في الرئيسية.
- **المصدر:** `SourceSummaryRow` (وسم الدرجة + سطر المصدر + أيقونة رابط) يفتح الرابط بالضغط، وتفاصيل «المعنى والفضل» تضيف قسمي «الوقت والمناسبة» و«المصدر والدرجة» مع زر «فتح المصدر الأصلي».
- **التنقّل بين الأذكار:** بطاقة الذكر المرتبط في الرئيسية فيها «السابق/التالي» داخل القسم نفسه (`AdhkarCatalog.previous/next`)، وعند بلوغ الهدف يصبح «التالي» هو الإجراء المميز («الذكر التالي»).
- **مسح السجل:** `DhikrRepository.clearHistory()` داخل معاملة: يحذف كل الجلسات، ويفصل `linkedSessionId` فقط عن العداد الحالي دون المساس بعدده أو عنوانه. الزر في شريط صفحة السجل يظهر فقط عند وجود جلسات، مع `ConfirmDialog` توضيحي.

## تذكيرات أذكار الصباح والمساء (من إصدار 1.2.0)

- **الجدولة:** حزمة `reminder/`:
  - `ReminderScheduler` (object): `nextTriggerAt(minuteOfDay, now)` دالة نقية (اليوم إن لم يمضِ الوقت وإلا الغد، بدون ثوانٍ) مختبرة في `ReminderSchedulerTest`. `syncAll(context, settings)` يجدول المفعّل ويلغي المعطّل لكل `REMINDER_PERIODS` (الصباح والمساء فقط؛ المتنوعة بلا تذكير). يستخدم `setExactAndAllowWhileIdle` عندما يسمح النظام (`Build < S` أو `canScheduleExactAlarms()`) وإلا `setAndAllowWhileIdle`، ويلتقط `SecurityException`.
  - `ReminderReceiver` (BroadcastReceiver غير مُصدَّر): يتحقق أن التذكير ما زال مفعّلًا في DataStore، يعرض الإشعار، ثم يعيد جدولة اليوم التالي.
  - `BootReceiver` (مُصدَّر): يعيد المزامنة بعد `BOOT_COMPLETED` و`MY_PACKAGE_REPLACED` و`TIME_SET` و`TIMEZONE_CHANGED` وتغيّر إذن المنبّهات الدقيقة. `DhikrRoot` يعيد المزامنة أيضًا عند كل بدء عملية بعد تحميل الإعدادات.
  - `ReminderNotifier`: قناة `adhkar_reminders` بأهمية `IMPORTANCE_HIGH`، أيقونة `ic_notification`، عنوان «حان وقت أذكار الصباح 🌅» / «حان وقت أذكار المساء 🌙»، ونقر الإشعار يفتح `MainActivity` بباقة `EXTRA_OPEN_PERIOD`؛ `MainActivity.consumeReminderIntent` (في `onCreate` و`onNewIntent`) يطلب `DhikrViewModel.requestPeriod` الذي يفتح تبويب الأذكار على الورد المطلوب (`AdhkarScreen` يستهلك الطلب). الانتقال ينتظر `currentBackStackEntryFlow.first()` قبل `navigateTab` حتى يكون الرسم البياني جاهزًا.
- **الإعدادات:** `AppSettings`: `reminderMorningEnabled=false, reminderMorningMinute=390 (6:30 ص), reminderEveningEnabled=false, reminderEveningMinute=1080 (6:00 م)`. القسم «التذكيرات» في صفحة الإعدادات فقط: مفتاح مستقل لكل تذكير، ويظهر صف «وقت التذكير» عند التفعيل فقط.
- **منتقي الوقت:** `ui/components/TimePickerDialog.kt` حوار عربي RTL مخصّص (معاينة كبيرة، مُدرّجان للساعة والدقيقة، مفتاح ص/م، أزرار دقائق سريعة ٠٠/١٥/٣٠/٤٥) بدل منتقي أندرويد اللاتيني. `ArabicText.formatTimeOfDay(minuteOfDay)` هو التنسيق الموحد («٦:٣٠ ص»).
- **أذونات الإشعارات (API 33+):** عند أول تفعيل يظهر حوار توضيحي «السماح بالإشعارات؟» ثم طلب النظام؛ إن رُفض يظهر حوار «الإشعارات غير مسموحة» بزر «فتح الإعدادات» (يعود التطبيق عند `ON_RESUME` فيفعّل التذكير تلقائيًا إن مُنح الإذن). إن كانت الإشعارات معطلة من النظام أصلًا يظهر نفس حوار الرفض مباشرة. لا يُطلب الإذن إلا عند التفعيل.
- **الصلاحيات في `AndroidManifest.xml`:** `POST_NOTIFICATIONS`، `RECEIVE_BOOT_COMPLETED`، `SCHEDULE_EXACT_ALARM`.
- **اختبار الإشعار الحقيقي يدويًا:** فعّل تذكيرًا بوقت بعد دقيقة أو دقيقتين ثم `adb shell dumpsys alarm | grep dhikr`، وانتظر الإشعار، واضغط عليه للتأكد من فتح الورد الصحيح (باردًا ودافئًا).

## تحديثات الرئيسية والتخطيط (من إصدار 1.2.0)

- شعار «ذِكر» أُزيل من الشريط العلوي للرئيسية (بقي `title = {}` مع زرّي «وضع الذكر» والقائمة). عنوان الذكر في `TitleHeader` موضوع داخل `Box(fillMaxWidth)` بمحاذاة وسط الشاشة حتى لا يزيحه زر التعديل، والوصف تحته بوسط الشاشة.
- `TasbeehTapArea`: فاصل ثابت `HINT_GAP = 42.dp` بين الميدالية وتلميح «اضغط في أي مكان للعدّ» (`HINT_HEIGHT = 24.dp`)، والقطر يُحسب بعد خصم مساحة التلميح حتى لا يتداخل معه على الشاشات القصيرة. وسوم الاختبار `tasbeeh_visual` و`tasbeeh_hint` لقياس التمركز في `HomeLayoutTest`.
- بطاقة الذكر المرتبط في الرئيسية: كل العناصر (الأيقونة، الاسم، السطر الفرعي، النص، زرّا السابق/التالي) على محور أفقي واحد، والنص بوسط البطاقة.

## الخطوط والتكبير الكبير (من إصدار 1.0.2)

- أندرويد يسمح بتكبير خط النظام حتى 2.0×. التطبيق يحدّ التكبير داخليًا عند `MAX_SUPPORTED_FONT_SCALE = 1.4f` في `ui/theme/Theme.kt` عبر `effectiveFontScale()`؛ ما فوق ذلك يُعرض بحد 1.4× حتى لا تُقطع النصوص. أي مكوّن جديد يجب أن يظل سليمًا عند 1.4×.
- الودجات (RemoteViews) لا تخضع لـ Compose، لذا `WidgetUpdater.applyClampedTextSizes()` تعيد ضبط أحجام نصوصها بنفس الحد.
- **قاعدة للأزرار والعناصر:** استخدم `heightIn(min = ...)` بدل `height(...)` الثابت، واسمح للنص بالالتفاف (`maxLines = 2` مع `TextAlign.Center`) إن كان الزر ضيقًا، حتى لا يُقتطع النص عند التكبير.
- عند اختبار أي تغيير واجهة: `adb shell settings put system font_scale 2.0` ثم أعد تشغيل التطبيق وتأكد أن كل النصوص ظاهرة، وبعدها أعدها إلى `1.0`.

## الأذكار وربطها بالهدف (من إصدار 1.1.0)

- كل نصوص الأذكار (صباح ومساء، ١٢ لكل ورد) في ملف واحد: `data/Adhkar.kt` (`AdhkarCatalog`). النصوص **منقولة حرفيًا** كما وردت ولا تُعدَّل في الكود؛ أي تصحيح مستقبلي يكون بتعديل النص في هذا الملف فقط.
- لكل ذكر: `id` بصيغة `morning:5` / `evening:5`، `counts` (أول عدد هو الافتراضي)، `countLabel` للعرض، `meaning` و`virtue`. المعوذات تستخدم `sections` لعرض السور الثلاث منفصلة ومجموعها ٩ (٣ لكل سورة). الأذكار التي لم يُحدَّد لها عدد في المصدر اعتُمدت «مرة واحدة».
- **الربط بالهدف:** العداد الحالي (`active_session`) فيه عمود `dhikrId` (اختياري). `DhikrRepository.applyDhikrGoal()` هي نقطة الدخول:
  - ذكر مختلف عن الحالي ⇒ يبدأ عداد جديد من الصفر (ويُحفظ التقدّم السابق في السجل إن لم يكن محفوظًا).
  - نفس الذكر ⇒ يغيّر الهدف/الاسم فقط ويُبقي العدد (مفيد للتبديل بين ١٠ و١٠٠ في التهليل).
  - `updateTarget()` اليدوي و`startNewSession()` و`continueSession()` تُلغي الربط؛ `resetCounter()` تُبقيه.
- **قاعدة بيانات Room إصدار 2:** الترقية من 1 إلى 2 عبر `DhikrDatabase.MIGRATION_1_2`. **مهم:** Room يحتفظ بأسماء الحقول كما هي (camelCase) — العمود اسمه `dhikrId` وليس `dhikr_id`. أي عمود جديد مستقبلًا يجب أن يطابق اسم الحقل في الكيان حرفيًا، ويُختبر الترقية بتثبيت إصدار قديم ثم تثبيت الجديد فوقه.
- **التنقّل:** الشريط السفلي: المسبحة، الأذكار، السجل، الإعدادات. صفحة الثيمات أصبحت صفحة فرعية تُفتح من «الإعدادات ← ثيم المسبحة» بزر رجوع (مسار `themes` بدون تبويب).

## تناسق الواجهة (من إصدار 1.1.1)

- **صفحات القوائم:** المقدّمة النصية توضع كأول عنصر داخل القائمة (لا مثبّتة فوقها) بنمط `bodyMedium` ولون `onSurfaceVariant` وحشوة `horizontal = 4.dp, vertical = 4.dp` — نفس نمط السجل والثيمات. المثبّت فوق القائمة يكون للمبدّل الوظيفي فقط (مثل `PeriodSwitcher`).
- **البطاقات:** زوايا 26dp، حشوة داخلية 18dp، خلفية `surfaceContainerLow`، إطار 1dp `outlineVariant` بشفافية 0.55، والبطاقة النشطة/المرتبطة بإطار 1.5dp `primary` بشفافية 0.75 (السجل والأذكار وبطاقة الذكر في الرئيسية).
- **تدرّج الأزرار:** الإجراء الأساسي المرتبط بالحالة النشطة وحده `Button` ممتلئ بالأخضر الأساسي، وبقية الإجراءات `FilledTonalButton` بألوان صريحة `primaryContainer`/`onPrimaryContainer` (لون Material الافتراضي للأزرار النغمية هو `secondaryContainer` الذهبي فيختل مع هوية التطبيق).
- **أيقونات الشرح:** «المعنى والفضل» تستخدم `AutoStories`، وعدّ الذكر بجانب العنوان يستخدم أيقونة `Repeat` صغيرة.
- **زر «عرض النص كاملًا»:** يظهر فقط عندما يكون النص مقصوصًا فعلًا (`onTextLayout.hasVisualOverflow` على التخطيط المطوي) — لا تعتمد على طول النص.
- **الحوارات الطويلة:** نافذة الحوار في وضع edge-to-edge تمتد بعرض الشاشة كله، لذلك أي حوار طويل (مثل منتقي هدف الأذكار) يقيّد ارتفاعه بـ `BoxWithConstraints` (`heightIn(max = maxHeight * 0.86f)`) مع `LazyColumn` داخلي، فيبقى زر «إلغاء» ظاهرًا فوق شريط التنقّل. الحوارات القصيرة تبقى على `AppDialog`.
- بطاقة الذكر المرتبط في الرئيسية تعرض العدد المختار فعلًا (مثل «١٠ مرات» للتهليل) بدل النص العام «١٠ مرات أو ١٠٠ مرة».

## الاهتزاز وبطاقة المشاركة (من إصدار 1.1.2)

- **الاهتزاز:** `VibrationStrength` في `data/AppSettings.kt` يحمل لكل درجة (خفيف/متوسط/قوي) المدة `durationMs` وقوة `amplitude` (0–255). القيم الحالية (محدّثة في 1.3.0): خفيف 20ms/150، متوسط 30ms/210، قوي 46ms/255. `Haptics.performPress` للضغطة، و`Haptics.performGoal` نبضتان عند بلوغ الهدف (مدة النبضة الأولى = مدة الضغطة × ~1.6: 32/46/66ms، والثانية +18ms بفاصل 80ms، وشدة الثانية = `min(255, base + 55)`). تغيير القوة أو تفعيل الاهتزاز من الإعدادات يعطي نبضة تجربة فورية (`DhikrViewModel`). عند تعديل القيم مستقبلًا حدّث هذا الجدول.
- **بطاقة الإنجاز:** `share/ShareCardRenderer` لم يعد يرسم خلفية خاصة به؛ أصبح يعيد استخدام نفس رسم المسبحة في الرئيسية:
  - الخلفية تدرّج `background → surfaceContainerLow` من لوحة الثيم الحالي (فاتح/داكن).
  - المسبحة تُرسم بنفس دوال `ui/components/TasbeehVisuals.kt` (`drawTasbeeh` و`drawOrnamentRule` و`countSizeFactor` و`countColorFor` و`ornamentColorFor` — كلها `internal` ومشتركة بين الكومبوزابل والرندرر) بثيم المستخدم (`TasbeehTheme`) ووضع النظام (`isDark`) والعدد والهدف الفعليين. **أي تعديل على شكل المسبحة في الرئيسية ينعكس تلقائيًا على البطاقة**، ولا تُضف رسمًا موازيًا في الرندرر.
  - `ShareCardData` يحمل `theme` و`isDark`؛ الرئيسية وصفحة تفاصيل الجلسة تمرّران `settings.tasbeehTheme` و`isDark`.
- **تخطيط البطاقة (محدّث في 1.4.1):** العرض ثابت `WIDTH = 1080` والارتفاع **على قد المحتوى** عبر `heightFor(context, data)` (نحو 961px لبطاقة بلا عنوان، 1204px لعنوان ووصف، 1308px لعنوان ووصف طويلين) فلا توجد مساحات فارغة كبيرة. التكوين من أعلى لأسفل بإيقاع مسافات واحد (ضيق داخل المجموعة، أوسع بين الأقسام) وكل النصوص في المحور الأفقي:
  - كلمة «ذِكْر» **مرة واحدة** في الأعلى مع الزخرفة الذهبية — لا عنوان بديل «ذكر» عند غياب عنوان الجلسة ولا سطر تذييل مكرر.
  - عنوان الجلسة (Amiri Bold 60، سطران كحد أقصى) والوصف (Tajawal Medium 32) عند وجودهما فقط.
  - الميدالية (`MEDALLION_R = 250`، و`MEDALLION_VISUAL = 0.94` هو حدّ رسم الحلقة) ثم وسم «تم بلوغ الهدف» (حبّة 68px) أو «٢٢ من ٣٣» (35px).
  - التاريخ الميلادي (34px) والهجري (32px ذهبي) **بدون وقت** (`ArabicText.formatDate` لا `formatDateTime`).
  - تذييل صغير في الأسفل: زخرفة + «للتحميل من GitHub» (25px) + `DOWNLOAD_URL` (رابط التحميل المباشر، يُطبع بلا `https://` بسطر LTR ويُصغَّر تلقائيًا بـ `fitToWidth` حتى يتّسع داخل 960px).
  - `ShareCardDialog` يضبط نسبة المعاينة من `bitmap.width / bitmap.height` لا من ثابت. اختبارات `ShareCardTest` (11) تتحقق من مطابقة الارتفاع للمحتوى، وصغر الهامشين العلوي والسفلي، وخلوّ ما بين الزخرفة والميدالية من أي نص عند غياب العنوان (لا تكرار لـ«ذِكْر»)، ووجود التذييل أسفل البطاقة.
  - لمعاينة البطاقات بصريًا: `ShareCardTest#writesSampleCardsForVisualReview` يكتب ٨ نماذج (ثيمات، فاتح/داكن، بلا عنوان، مع تقدّم، عنوان ووصف طويلان) في مجلد ملفات التطبيق الخارجي. ثبّت APK التطبيق والاختبار ثم:
    `adb shell am instrument -w -e class 'com.dhikr.app.share.ShareCardTest#writesSampleCardsForVisualReview' com.dhikr.app.test/androidx.test.runner.AndroidJUnitRunner`
    واسحبها من `/sdcard/Android/data/com.dhikr.app/files/`. (مهم: `connectedDebugAndroidTest` يحذف التطبيق بعد الجولة فتضيع الملفات — استخدم `am instrument` مباشرة.)

## الهوية والأيقونات (من إصدار 1.2.1)

- **أيقونة التطبيق:** اللوجو الأخضر الجديد (مسبحة خضراء حول كلمة «ذِكر» مع ميدالية «+») حلّ محل الشعار القديم في كل مقاسات `mipmap-*`. ملف المصدر الأصلي بصيغة PNG مربّع 1254×1254 بخلفية سوداء خارج الزوايا المستديرة، وقد حُوّل إلى:
  - `ic_launcher.png` (48/72/96/144/192): اللوجو بزوايا مستديرة شفافة (قناع ألفا من الحواف السوداء المتصلة + تنعيم 1px).
  - `ic_launcher_round.png`: قص دائري ناعم الحواف من اللوجو نفسه.
  - `ic_launcher_foreground.png` (108/162/216/324/432): خلفية بلون `ic_launcher_background` (#063F12) واللوجو في المنتصف بعرض **65.5%** من اللوحة (أصغر من نسبة 69.2% القديمة حتى تظهر الشرّابة والأشعة كاملة داخل قناع الدائرة في المشغّلات).
  - `drawable/ic_launcher_monochrome.xml`: أيقونة الثيمات (Android 13+) — ٩ حبات على حلقة نصف قطرها 24.5 حول (54، 52.5) + ميدالية دائرية نصف قطرها 8.4 عند (54، 77) بداخلها «+» مفرّغة بـ `fillType="evenOdd"`.
  - **لتغيير اللوجو مستقبلًا:** بدّل PNG في `mipmap-*/ic_launcher*.png` بنفس المقاسات (مع الحفاظ على نسبة 65.5% في الـ foreground) وعدّل `ic_launcher_monochrome.xml`، ثم تحقق بصريًا من الأقنعة الدائرية والمربعة.
- **أيقونة الإشعار (`ic_notification.xml`):** حلقة من ٩ حبات بيضاء حول «+» صغير في المنتصف (نفس فكرة اللوجو) بدل الحلقة والماسة القديمة.
- **أيقونات مخصّصة داخل التطبيق (`ui/components/AppIcons.kt`):** `AppIcons.Tasbeeh` — حلقة من ٩ حبات (نصف قطر 7.35، حبة 2.15 داخل إطار 24) حول «+» صغير، تُرسم بـ `ImageVector.Builder`. تُستخدم في:
  - تبويب «المسبحة» في شريط التنقّل السفلي (بدل `Countertops` غير المعبّر).
  - زرّا «العودة إلى المسبحة» في بطاقة السجل وصفحة تفاصيل الجلسة (بدل `EventAvailable` و`PlayArrow`).
- **جدول استبدال الأيقونات في 1.2.1 (لأجل أيقونات أوضح وأكثر ألفة):**
  | الموضع | قبل | بعد |
  | --- | --- | --- |
  | تبويب المسبحة | `Countertops` | `AppIcons.Tasbeeh` |
  | تبويب أذكار متنوعة | `Stars` | `CollectionsBookmark` |
  | «تصفير» في الرئيسية | `Refresh` | `RestartAlt` (نفس أيقونة إعادة الضبط) |
  | «إظهار عنوان الذكر» | `Title` (حرف T) | `AutoMirrored.ShortText` |
  | «اهتزاز بلوغ الهدف» | `TouchApp` | `Celebration` |
  | «آخر نشاط» في السجل والتفاصيل | `Update` | `Schedule` (ساعة) |
  | «العودة إلى المسبحة» | `EventAvailable` / `PlayArrow` | `AppIcons.Tasbeeh` |
- الصور في `docs/screenshots/` حُدّثت في 1.2.1 لتظهر الأيقونات الجديدة.

## الإعدادات والثيمات والاهتزاز (من إصدار 1.3.0)

- **نظام المسافات في صفحة الإعدادات (`ui/screens/SettingsScreen.kt`):** هوامش الصفحة 16dp، داخل البطاقة 16dp، الفواصل 16dp، الصفوف `heightIn(min = 64.dp)` بحشوة رأسية 12dp، بين عنوان القسم والبطاقة 10dp، وبين البطاقة والقسم التالي 26dp، والحاشية 8dp تحت البطاقة. كل الأقسام تُبنى عبر `SettingsSectionLabel(text, top = 18.dp)` و`SectionCard(contentPadding = PaddingValues(vertical = 4.dp))`؛ أي قسم جديد يتبع النمط نفسه. الحاشية عبر `SettingsFootnote`، والفاصل عبر `SettingsDivider`، والسهم عبر `RtlChevron()` (غلاف حول `KeyboardArrowLeft` المهجورة).
- **التذكيرات:** عند التفعيل يظهر صف «وقت التذكير» بشكل حبّة (`Surface` بشكل 16dp بخلفية `primaryContainer` بشفافية 0.45) فيه أيقونة `Schedule` والوقت الحالي وسهم، بوسم `reminder_time_morning` / `reminder_time_evening`.
- **تواصل معنا:** قسم قبل «البيانات» فيه صف بوسم `settings_contact` يفتح `CONTACT_FORM_URL` (نموذج Google: https://forms.gle/6jvRKBXp6rBVhTg69) عبر `Intent.ACTION_VIEW` داخل `openContactForm(context)`، مع رسالة «تعذّر فتح المتصفح» إن لم يتوفر متصفح.
- **سطر المناسبة تحت التاريخ الهجري:** `util/Occasions.kt` (object): `next(today: LocalDate)` يقارن تواريخ `HijrahDate` (أم القرى) للمناسبات: ١ محرم (العام الهجري الجديد)، ١٠ محرم (عاشوراء)، ٢٧ رجب (الإسراء والمعراج)، ١ رمضان، ١ شوال (عيد الفطر)، ٩ ذو الحجة (يوم عرفة)، ١٠ ذو الحجة (عيد الأضحى) — ويختار الأقرب مع فحص السنة الحالية والتالية. `upcoming(offsetDays)` يطبّق `hijriOffsetDays` من الإعدادات. `label(occasion)` نصوص جاهزة: «اليوم: …» / «غدًا: …» / «بعد غد: …» / «باقي ٣–١٠ أيام على …» / «باقي N يومًا على …» (ومع مضاعفات المئة «يوم»). داخل `HijriPreview` يظهر السطر بأيقونة `HourglassEmpty` مقاس 15dp بنمط `labelMedium` تحت الفاصل، بوسم `hijri_occasion`. **تنبيه:** في تقويم أم القرى قد يقع ٩ و١٠ ذي الحجة في اليوم الميلادي نفسه (الشهر ٢٩ يومًا)؛ لذلك اختبار التسلسل يعتمد `eidAdha == arafah.plusDays(1)` ولا يفترض `daysUntil == 1`.
- **ملخص ملاحظات التحديث:** `UpdateChecker.summarizeNotes(raw, maxBullets = 5, maxCharsPerBullet = 90)`: يحذف العناوين (`#`) ورموز القوائم (• - * ✓ 1.)، ويقصّ السطور الطويلة عند آخر مسافة مع «…»، ويعيد أول ٥ نقاط. يستخدمه `UpdateDialog` داخل بطاقة «ما الجديد» (سطر لكل نقطة: «•» + النص). **اكتب ملاحظات الإصدار على GitHub نقاطًا قصيرة (≤ ٩٠ حرفًا) بالعربية الفصحى؛** ما زاد عن خمس نقاط لا يظهر.
- **الاهتزاز الأقوى:** قيم `VibrationStrength` الجديدة: خفيف 20ms/150، متوسط 30ms/210، قوي 46ms/255. `Haptics.performGoal` (نبضتان): الأولى 32/46/66ms بفاصل 80ms، والثانية +18ms، وشدة الثانية `min(255, base + 55)`.
- **الثيمات العشرة:** `TasbeehTheme`: الكلاسيكي، البسيط، الهندسي، الزجاجي، الفخم، السبحة + الجديدة: `NIGHT` (ليلي — سماء ليلية بهلال ونجوم ذهبية)، `ROSE` (ورد — بتلات وردية بلمسة ذهبية)، `SEA` (بحري — أمواج بتدرّج أزرق)، `SAND` (رملي — رمال دافئة بخطوط هادئة). كل ثيم جديد يحتاج: حالة في `TasbeehTheme` + فرعًا في `drawTasbeeh` (بنسختيه الفاتحة والداكنة) + دوال `countColorFor` و`ornamentColorFor` و`countSizeFactor` + خلفية معاينة في `ThemesScreen.themePreviewBackground`. اختبار `SettingsScreenTest.newThemesAreAvailableInTheThemePicker` يمر على العشرة.
- **منتقي الهدف الافتراضي (`TargetPickerDialog` في `ui/components/Dialogs.kt`):** بطاقات بدل أزرار الاختيار النصية: شبكة ٢×٢ (٣٣/عدد قصير، ١٠٠/عدد متوسط، ١٬٠٠٠/عدد كبير، بلا عدد/بلا توقف) ثم بطاقة «عدد مخصص» بعرض كامل. البطاقة المختارة `primaryContainer` بشفافية 0.70 + إطار 1.5dp `primary` + شارة ✓. كل بطاقة `selectable(role = Role.RadioButton)` داخل `selectableGroup()`، والوسوم `target_option_33/100/1000/none/custom`. الحقل المخصص يظهر بـ `AnimatedVisibility` مع زر «اعتماد» معطّل حتى يصح الرقم. العقد (المعاملات ورسالة «تم تعيين الهدف الافتراضي») لم يتغير.

- **الصور:** `docs/screenshots/` حُدّثت في 1.3.0: أُضيفت `settings-top` و`settings-hijri` و`settings-contact` و`target-picker` و`themes` و`home-night`/`home-sea`/`home-rose`/`home-sand`، وحُدّثت `settings-reminders`؛ وجدول README يعرض ٢٤ صورة. لالتقاط صور جديدة: `adb exec-out screencap -p > file.png` بعد ضبط `cmd uimode night no/yes` و`settings put system font_scale 1.0`، واستخرج إحداثيات اللمس من `uiautomator dump` (وليس من الصورة المصغّرة).

## الودجات الثمانية (من إصدار 1.4.0)

- **الأنواع:** `widget/WidgetUpdater.kt` فيه `enum class WidgetKind(val layoutRes: Int)`: `SMALL` (٢×٢ تفاعلية)، `STRIP` (٤×١ تفاعلية)، `MEDIUM` (٣×٢ تفاعلية)، `CUSTOM` (٣×٣ تفاعلية: حبّات + تراجع − + وسم الهدف + اختصار وضع الذكر)، `ADHKAR` (٤×٢ ورد اليوم)، `HIJRI` (٢×٢ التاريخ الهجري + المناسبة)، `STATS` (٢×٢ حصيلة الذكر)، `SHORTCUTS` (٤×١ أربعة اختصارات). لكل نوع: مزوّد `BaseDhikrWidgetProvider` فرعي في نفس الملف، ولاحقة `res/layout/widget_*.xml`، و`res/xml/widget_*_info.xml` فيه `previewLayout` (معاينة حقيقية في المنتقي)، وتسجيل `<receiver>` مُصدَّر في `AndroidManifest.xml` مع فلتر `APPWIDGET_UPDATE`. **إضافة ودجة جديدة = الأنواع الأربعة + إدخال في `WidgetKind` و`PROVIDERS` و`bind*` و`applyClampedTextSizes`.**
- **البيانات:** `data class WidgetData(active, totalCount, totalSessions, hijri, weekday, occasion, adhkar, adhkarPeriod)` ودالة نقية `composeWidgetData(active, settings, totals, now, hour)` (تطبّق `hijriOffsetDays` و`Occasions.next` و`WidgetContent.adhkarOfDay`) — يسهل اختبارها بلا جهاز. `WidgetUpdater.loadData(context)` تقرأ الإعدادات و`repository.totals()` ثم تستدعيها.
- **قواعد المحتوى (`widget/WidgetContent.kt`، مغطّاة في `WidgetContentTest`):**
  - ورد اليوم: الصباح من الساعة ٤ حتى ١٥، والمساء من ١٦ حتى ٣، والذكر المختار هو `floorMod(date.toEpochDay(), count)` من أذكار الورد التي لا يتجاوز نصّها `PREVIEW_MAX_CHARS = 170` حرفًا (وإن لم يوجد فكل أذكار الورد) — فيتجدّد يوميًا لكل مستخدم بنفس الترتيب.
  - `sessionsLabel(count)`: «٠ جلسة» / «جلسة واحدة» / «جلستان» / «٣ جلسات» (٣–١٠) / «٣٤ جلسة».
- **الإجماليات والتراجع:** `DhikrRepository.totals()` يعيد `Totals(totalCount, sessions)`: إن كان العدّاد مرتبطًا بجلسة محفوظة فالمجموع هو مجموع الجلسات فقط (بلا تكرار)، وإن كان غير مرتبط وعدده > ٠ فيُضاف عدده وجلسة واحدة. `DhikrRepository.decrement()` يخفض واحدًا داخل القفل والمعاملة ولا ينزل عن الصفر، ويزامن الجلسة المرتبطة. كلتاهما مغطّاتان في `DhikrRepositoryTest`.
- **التحديث اللحظي (push):** `DhikrRepository.notifyWidgets` يستدعي `WidgetUpdater.refresh(context)` (كوروتين على `Dispatchers.Default` → `updateAll`) بعد كل تغيير. `BaseDhikrWidgetProvider.onUpdate` يستخدم `goAsync()` + `loadData` + `updateIds` ثم `finish()`، و`onAppWidgetOptionsChanged` يعيد الرسم عند تغيير الحجم. `DhikrApp` (عند الإقلاع وتغيير الإعدادات) و`BootReceiver` (إقلاع، تحديث الحزمة، تغيير التاريخ/الوقت/المنطقة) يستدعي `refresh` أيضًا. ودجات `ADHKAR`/`HIJRI`/`STATS` لها `updatePeriodMillis = 1800000` (٣٠ دقيقة) لتجديد الورد والمناسبة دون فتح التطبيق.
- **الأزرار والاختصارات:** `DhikrWidgetActionReceiver` (غير مُصدَّر، `PendingIntent.getBroadcast` مع `FLAG_INCLUDE_STOPPED_PACKAGES`) يعالج `ACTION_WIDGET_INCREMENT` (`app.graph.handleTapAndWait(settings)` ثم `updateAll`) و`ACTION_WIDGET_DECREMENT` (`repository.decrement()`). النقر على جسم الودجة يفتح التطبيق (`mainIntent`: `ACTION_MAIN`/`CATEGORY_LAUNCHER` مع `NEW_TASK|CLEAR_TOP|SINGLE_TOP`). الاختصارات تستخدم `ScreenOffActivity` أو `openTabPendingIntent`/`openPeriodPendingIntent` بباقات `MainActivity.EXTRA_OPEN_TAB` (`home`/`adhkar`/`history`) و`EXTRA_OPEN_PERIOD` (`morning`/`evening`)، ويعالجها `consumeLaunchIntent` في `onCreate` و`onNewIntent` عبر `DhikrViewModel.requestRoute`/`requestPeriod` (نفس مسار الإشعارات).
- **قيد RemoteViews:** لا يُسمح بـ `<View>` عادي داخل تخطيطات الودجات (`Class not allowed to be inflated android.view.View`) — استخدم `ImageView` بخلفية لونية للفواصل. الألوان من `widget_*` في `values/colors.xml` و`values-night/colors.xml` (تتبع وضع النظام). لا تعتمد على `sp` وحدها: `applyClampedTextSizes` يثبّت الأحجام بالبكسل بحد 1.4×، وودجات ٢×٢ عند 1.2×، حتى لا يُقتطع النص عند تكبير الخط.
- **معاينة بصرية لكل الودجات:** `WidgetGalleryTest` يرسم الودجات الثمانية عبر `RemoteViews.apply` بأحجامها (156×156، 320×76، 320×156، 320×236…) فاتح/داكن، بحجم خط 1.0 و1.4، وحالات (صفر، بلوغ الهدف، بلا هدف، مناسبة اليوم…) ويكتب الصور في `/sdcard/Android/data/com.dhikr.app/files/widget-previews/`. شغّله بـ `am instrument` (لا `connectedDebugAndroidTest` لأنه يحذف التطبيق) ثم:
  `adb pull /sdcard/Android/data/com.dhikr.app/files/widget-previews "C:/tmp/widget-previews"`.
  منه أُخذت `docs/screenshots/widgets-gallery.png` (تجميع الودجات الفاتحة).
- **ملاحظة عن المحاكي:** منتقي الودجات في أندرويد 15 لا يستجيب لأوامر `input swipe`/`DPAD`، ولا تدعم `cmd appwidget` من adb؛ للتحقق من ودجة حقيقية اسحبها من المنتقي بـ `input draganddrop x1 y1 x2 y2 ms`، وللتحقق من بقية الأشكال اعتمد على `WidgetGalleryTest`.
- **صور 1.4.0:** أُضيفت `widgets-gallery` (الودجات الثمانية) و`widgets-picker` (منتقي الودجات) و`widgets-home` (المسبحة الكبيرة على شاشة رئيسية حقيقية)؛ جدول README يعرض ٢٧ صورة.

## البنية

| المسار | الوظيفة |
| --- | --- |
| `data/` | Room (الجلسات + العداد الحالي) وDataStore (الإعدادات) وكتالوج الأذكار (`Adhkar.kt` + `AdhkarMisc.kt`) |
| `reminder/` | جدولة تذكيرات الصباح والمساء، استقبال المنبّه، إعادة الجدولة بعد الإقلاع، وبناء الإشعار |
| `ui/` | شاشات Compose (المسبحة، الأذكار، السجل، التفاصيل، الثيمات، الإعدادات) |
| `widget/` | ودجات الشاشة الرئيسية |
| `share/` | رسم بطاقة الإنجاز ومشاركتها/حفظها |
| `update/` | فحص إصدارات GitHub، التنزيل، والتثبيت |
| `util/` | الأرقام العربية، التاريخ الهجري، الاهتزاز، الصوت |

**التقنيات:** Kotlin 2.0 · Jetpack Compose (Material 3) · Room (KSP) · DataStore · Navigation Compose · Coroutines/StateFlow · AGP 8.7 · minSdk 26 · targetSdk 35.
