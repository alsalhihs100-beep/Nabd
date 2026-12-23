# نبض MC801A 11.0

تطبيق أندرويد عربي لمراقبة الشبكة وقياس سرعة التنزيل. فحص دعم حد السرعة للقراءة فقط.

بيانات الخلايا من [OpenCellID](https://opencellid.org/) بموجب [CC BY-SA 4.0](https://creativecommons.org/licenses/by-sa/4.0/).

## البناء
استخدم JDK 17 وGradle 8.9 مع Android SDK 35. شغّل الأمر التالي من جذر المستودع.

```sh
gradle testDebugUnitTest assembleDebug
```

ملف الاختبار في `build/outputs/apk/debug/`. توقيع الاختبار مختلف عن توقيع الإصدار المثبت.
