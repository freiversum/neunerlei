/* Mockup 0.3: Rekorde und Statistik. Beispielwerte, keine echten Messungen. */
const POKAL='<svg viewBox="0 0 24 24"><path d="M19 5h-2V3H7v2H5a2 2 0 0 0-2 2v1c0 2.55 1.92 4.63 4.39 4.94A5.01 5.01 0 0 0 11 15.9V19H7v2h10v-2h-4v-3.1a5.01 5.01 0 0 0 3.61-2.96C19.08 12.63 21 10.55 21 8V7a2 2 0 0 0-2-2zM5 8V7h2v3.82C5.84 10.4 5 9.3 5 8zm14 0c0 1.3-.84 2.4-2 2.82V7h2v1z"/></svg>';
let alt=false;
const T9=[[251,'28. November',14,2,346],[702,'14. Dezember',23,9,797],[1012,'30. Dezember',8,6,1219],[1987,'21. Dezember',3,4,2082]];
const ZEIT={6:[[58,'3. Dezember',5,0,74],[96,'9. Dezember',4,1,121],null,null],9:T9,12:[[1108,'26. Dezember',3,1,1290],[1874,'27. Dezember',1,0,1874],null,null],16:[null,null,null,null]};
const TAGE=[['30. Dezember','Ohne Hinweise',724],['29. Dezember','1 Hinweis',801],['28. Dezember','Ohne Hinweise',763]];
let det=2;
const spiele=n=>n===1?'1 Spiel':n+' Spiele';
stats=function(){
  const z=ZEIT[statSize];
  $('#stats').innerHTML=`<h1>Statistik</h1>`+
  (alt?'':`<button class="rek" id="st-n"><div><h4>Neuester Rekord</h4><b>${fmt(1012)}</b><p>9 × 9, Schwer<br>1:52 schneller als zuvor</p></div><i>${POKAL}</i></button>`)+
  `<h3>Bestzeiten</h3>${seg(SZ,statSize,'st')}<div class="zeiten">${z.map((d,i)=>`<button data-d="${i}" class="${!alt&&statSize===9&&i===2?'neu':''}"><strong>${DIFF[i]}</strong><b>${d?fmt(d[0]):'–'}</b><small>${d?(alt?spiele(d[2]):d[1]):'Noch kein Spiel'}</small></button>`).join('')}</div>
  <h3>Serien und Höchstwerte</h3><div class="list">
  <div class="dz"><div><strong>Tage in Folge gespielt</strong><small>${alt?'Beginnt mit dem nächsten Spiel':'Aktuell 5 Tage'}</small></div><b>${alt?'–':12}</b></div>
  <div class="dz"><div><strong>Ohne Hinweis in Folge</strong><small>${alt?'Beginnt mit dem nächsten Spiel':'Aktuell 4 Spiele'}</small></div><b>${alt?'–':9}</b></div>
  <div class="dz"><div><strong>Meiste Sudokus an einem Tag</strong><small>${alt?'Beginnt mit dem nächsten Spiel':'26. Dezember'}</small></div><b>${alt?'–':6}</b></div></div>
  <h3>Insgesamt</h3><div class="summe"><div><b>61</b><small>gelöst</small></div><div><b>13:41 h</b><small>Spielzeit</small></div><div><b>46</b><small>ohne Hinweis</small></div></div>
  <h3>Sudoku des Tages</h3><div class="list">${TAGE.map(t=>`<div class="dz t"><div><strong>${t[0]}</strong><small>${t[1]}</small></div><b>${fmt(t[2])}</b></div>`).join('')}</div>
  <button class="btn text" style="align-self:center" id="st-a">Alle 18 anzeigen</button>
  <button class="btn tonal" style="align-self:center" id="st-r">Statistik zurücksetzen</button>`;
  segs('#stats',(k,v)=>{statSize=v;stats()});
  $$('#stats [data-d]').forEach(b=>b.onclick=()=>{det=+b.dataset.d;if(ZEIT[statSize][det])go('detail');else snack('Hier hast du noch kein Sudoku gelöst.')});
  if($('#st-n'))$('#st-n').onclick=()=>{statSize=9;det=2;go('detail')};
  $('#st-a').onclick=()=>snack('Zeigt die ganze Liste. Im Mockup ohne Funktion.');
  $('#st-r').onclick=()=>dialog('Statistik zurücksetzen?','Alle Rekorde, Serien und Zähler werden gelöscht.','Zurücksetzen',()=>snack('Im Mockup bleiben die Beispielwerte stehen.'))};
document.querySelector('.stage').insertAdjacentHTML('beforeend','<section class="screen" id="s-detail"><div class="top"><button class="ib" id="d-b" aria-label="Zurück"></button><div class="t"><h2 id="d-t"></h2><p id="d-u"></p></div></div><div class="scroll" id="detail"></div></section>');
$('#d-b').innerHTML=ic('back');$('#d-b').onclick=()=>go('stats');
function detail(){
  const d=ZEIT[statSize][det],n=d[2],hell=d[3];$('#d-t').textContent=DIFF[det];$('#d-u').textContent=`${statSize} × ${statSize}`;
  /* Schwer 9×9: 8 Spiele, 6 ohne Hinweis; Mittel daraus 1219 s. Andere Stufen: Beispielreihe aus Bestzeit und Schnitt. */
  let L=statSize===9&&det===2?[[1548,'5. Dezember'],[1322,'9. Dezember'],[1161,'16. Dezember'],[1124,'19. Dezember'],[1147,'26. Dezember'],[1012,'30. Dezember']]
    :Array.from({length:Math.min(n,14)},(_,i,m=Math.min(n,14))=>[i===m-2||m===1?d[0]:Math.round(d[4]*(1.14-.02*i+.07*((i*5)%4))),d[1]]);
  const R=[...L].sort((a,b)=>a[0]-b[0]).slice(0,5),mx=Math.max(...L.map(x=>x[0]));
  $('#detail').innerHTML=`<div class="rek"><div><h4>Bestzeit</h4><b>${fmt(d[0])}</b><p>${d[1]}</p></div><i>${POKAL}</i></div>
  <h3>Deine besten Zeiten</h3><div class="list">${R.map((r,i)=>`<div class="dz rang${i?'':' eins'}"><em>${i+1}</em><small>${r[1]}</small><b>${fmt(r[0])}</b></div>`).join('')}</div>
  <h3>Verlauf</h3><div class="verl"><div class="kopf"><span id="v-l">Letzte ${L.length} Spiele ohne Hinweis</span><span id="v-r">Ø ${fmt(d[4])}</span></div><div class="balken">${L.map((x,i)=>`<button data-i="${i}" class="${x[0]===d[0]?'top1':''}" style="--h:${x[0]/mx*100}%" aria-label="${x[1]}, ${fmt(x[0])}"></button>`).join('')}</div><div class="fuss"><span>älter</span><span>neuer</span></div></div>
  <div class="summe"><div><b>${n}</b><small>gelöst</small></div><div><b>${hell}</b><small>${hell===1?'Hinweis':'Hinweise'}</small></div><div><b>${fmt(statSize===9&&det===2?10112:n*d[4]+90)}</b><small>Spielzeit</small></div></div>`;
  $('#detail').scrollTop=0;
  $$('.balken button').forEach(b=>b.onclick=()=>{$$('.balken .an').forEach(x=>x.classList.remove('an'));b.classList.add('an');$('#v-l').textContent=L[b.dataset.i][1];$('#v-r').textContent=fmt(L[b.dataset.i][0])});
}
const go2=go;go=function(s){if(s!=='detail')return go2(s);detail();go2('detail')};
function sieg(rek){go('game');G.done=true;update();
  $('#win').innerHTML=`<h2 style="${rek?'font-size:43px':''}">${rek?'Neue Bestzeit!':'Glückwunsch!'}</h2><div class="big"><div><span>${rek?'9 × 9, Schwer':'Zeit'}</span><b>${fmt(rek?1012:1060)}</b><span>Ohne Hinweise</span></div></div><p class="abst">${rek?'1:52 schneller als zuvor<br>Fünfter Tag in Folge':'Deine zweitbeste Zeit,<br>0:48 hinter der Bestzeit'}</p><div class="acts"><button class="btn xl" id="w1">Neues Spiel</button><button class="btn text" id="w2">Spielfeld anzeigen</button></div>`;
  $('#win').classList.add('on');$('#phone').classList.add('won');
  const zu=f=>()=>{$('#win').classList.remove('on');$('#phone').classList.remove('won');f&&f()};$('#w1').onclick=zu(()=>go('home'));$('#w2').onclick=zu()}
const weg=()=>{$('#win').classList.remove('on');$('#phone').classList.remove('won');$('#scrim').classList.remove('on')};
const S3={rekorde(){alt=false;statSize=9;go('stats');$('#stats').scrollTop=0},unten(){S3.rekorde();$('#stats').scrollTop=9999},detail(){alt=false;statSize=9;det=2;go('detail')},detailunten(){S3.detail();$('#detail').scrollTop=9999},sieg(){sieg(true)},sieg2(){sieg(false)},update(){alt=true;statSize=9;go('stats');$('#stats').scrollTop=0}};
$('.panel').innerHTML=`<div><h2>Neunerlei 0.3: Rekorde</h2><p style="margin-top:12px">Beispielwerte. Am Spiel und an der Eingabe ändert sich nichts.</p></div>
<div><h3>Ansichten</h3><div class="sc">${[['rekorde','Statistik'],['detail','Eine Schwierigkeit'],['sieg','Sieg mit Bestzeit'],['sieg2','Sieg ohne Bestzeit'],['update','Nach dem Update']].map(([k,l])=>`<button data-s="${k}">${l}</button>`).join('')}</div></div>
<div><h3>Neu</h3><ol><li>Neuester Rekord steht ganz oben, über alle Größen hinweg.</li><li>Vier Bestzeiten auf einen Blick, antippen öffnet Bestenliste und Verlauf.</li><li>Serien und Höchstwerte.</li><li>Das Siegbild nennt den Abstand zur Bestzeit.</li></ol><p>Bestzeiten zählen wie bisher nur ohne Hinweise.</p></div>
<div><h3>Farbe</h3><div class="dots" id="p-col"></div></div><dl id="mon" hidden></dl>`;
panel=()=>{const f=$('#p-col');f.innerHTML=[[150,'Grün'],[235,'Blau'],[20,'Koralle'],[85,'Ocker']].map(([h,l])=>`<button data-h="${h}" aria-label="${l}" aria-pressed="${h===hue}" style="background:oklch(${dark?.8:.55} .125 ${h})"></button>`).join('')+`<button class="hd">${dark?'Hell':'Dunkel'}</button>`;
  $$('#p-col [data-h]').forEach(b=>b.onclick=()=>{hue=+b.dataset.h;theme();panel()});$('.hd').onclick=()=>{dark=!dark;theme();panel()}};
$$('.panel [data-s]').forEach(b=>b.onclick=()=>{weg();S3[b.dataset.s]()});
panel();weg();(S3[H2[0]]||S3.rekorde)();
