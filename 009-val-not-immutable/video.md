<div dir="rtl" align="right">

<h1>009 · val معناها إن الليستة مش هتتغير؟</h1>

<ul>
  <li><b>العنوان:</b> val معناها إن الليستة مش هتتغير؟</li>
  <li><b>التاريخ:</b> 2026-12-14</li>
  <li><b>الحالة:</b> جاهز (مش منشور على يوتيوب)</li>
  <li><b>المدة:</b> 37.60 ثانية، 1080×1920، صوت وصورة</li>
  <li><b>الملف:</b> <code>val-not-immutable-1080x1920.mp4</code></li>
</ul>

<h2>الوصف</h2>

<p><code>val</code> بتثبّت الاسم مش المحتوى. <code>list.add(3)</code> شغال عادي، إنما إعادة الإسناد <code>list = mutableListOf(3)</code> بيرفضها الكومبايلر بـ <code>Val cannot be reassigned</code>. و<code>listOf</code> للقراءة بس، وأي تعديل عليها بيرمي <code>UnsupportedOperationException</code>. ولو محتاج نسخة معدلة، استخدم <code>toList()</code> أو <code>mutableListOf()</code>.</p>

<h2>نص الكابشن</h2>

<p>val بتثبّت الاسم… مش الليستة</p>

</div>
