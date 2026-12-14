<div dir="rtl" align="right">

<h1>017 · commit ولا apply في SharedPreferences؟</h1>

<ul>
  <li><b>العنوان:</b> commit ولا apply في SharedPreferences؟</li>
  <li><b>التاريخ:</b> 2026-12-14</li>
  <li><b>الحالة:</b> جاهز (مش منشور على يوتيوب)</li>
  <li><b>المدة:</b> 35.80 ثانية، 1080×1920، صوت وصورة</li>
  <li><b>الملف:</b> <code>commit-vs-apply-1080x1920.mp4</code></li>
</ul>

<h2>الوصف</h2>

<p><code>commit</code> بيكتب على القرص على الـ main thread وبيفضل مستني لحد ما الكتابة تخلص، فالواجهة بتتجمّد. <code>apply</code> بيكتب في الذاكرة فوراً ويرجع، والكتابة على القرص بتحصل في الخلفية. لو بتغيّر إعداد من الواجهة زي الوضع الليلي، استخدم <code>apply</code>.</p>

<h2>نص الكابشن</h2>

<p>commit بيستنى القرص… apply بيرجع فوراً</p>

</div>
