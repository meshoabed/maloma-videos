<div dir="rtl" align="right">

<h1>005 · ألف Thread بيوقعوا التطبيق و 10 آلاف coroutine عادي؟</h1>

<ul>
  <li><b>العنوان:</b> ألف Thread بيوقعوا التطبيق و 10 آلاف coroutine عادي؟</li>
  <li><b>التاريخ:</b> 2026-12-14</li>
  <li><b>الحالة:</b> جاهز (مش منشور على يوتيوب)</li>
  <li><b>المدة:</b> 36.28 ثانية، 1080×1920، صوت وصورة</li>
  <li><b>الملف:</b> <code>threads-vs-coroutines-1080x1920.mp4</code></li>
</ul>

<h2>الوصف</h2>

<p>كل Thread بياخد حوالي 1 ميجا من الذاكرة، فـ 1000 Thread = 1 جيجا، والتطبيق بيقع بـ <code>java.lang.OutOfMemoryError: pthread_create failed</code>. نفس الشغل بالكوروتين: 18,000 coroutine على 4 تريدس بس، لأن الكوروتين مش بيمسك تريد لوحده وبيوقف من غير ما يقفل الخيط. وبعدها <code>viewModelScope.launch</code> مع <code>Dispatchers.IO</code> و<code>Dispatchers.Default</code>، وإن <code>new Thread</code> و<code>AsyncTask</code> خلاص باي باي.</p>

<h2>نص الكابشن</h2>

<p>1000 Thread = 1 جيجا… و18 ألف coroutine على 4 تريدس عادي</p>

</div>
