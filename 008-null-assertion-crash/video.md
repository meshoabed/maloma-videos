<div dir="rtl" align="right">

<h1>008 · !! هو اللي بيوقع تطبيقك؟</h1>

<ul>
  <li><b>العنوان:</b> !! هو اللي بيوقع تطبيقك؟</li>
  <li><b>التاريخ:</b> 2026-12-14</li>
  <li><b>الحالة:</b> جاهز (مش منشور على يوتيوب)</li>
  <li><b>المدة:</b> 34.24 ثانية، 1080×1920، صوت وصورة</li>
  <li><b>الملف:</b> <code>null-assertion-crash-1080x1920.mp4</code></li>
</ul>

<h2>الوصف</h2>

<p>علامة التعجب المزدوجة <code>!!</code> في كوتلن معناها «أنا ضامن إن القيمة مش null» — ولو طلعت null، التطبيق بيقع فورًا بـ <code>NullPointerException</code>. الفيديو بيوري الكراش في <code>MainActivity.onCreate(MainActivity.kt:42)</code>، و٣ أماكن بيحصل فيها الكلام ده: قيمة جاية من الـ intent، و response من الـ API، وملف من التخزين. والبديل: <code>?.</code> بقيمة افتراضية، أو <code>requireNotNull</code> برسالة واضحة.</p>

<h2>نص الكابشن</h2>

<p>الـ !! مش بتحمي من الـ null… هي بس بتوعد إنه مش هيحصل</p>

</div>
