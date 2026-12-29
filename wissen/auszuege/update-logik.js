// AUSZUG aus index.html, automatisch erzeugt. Allein nicht lauffähig (nutzt toast, openSheet, plug, NP, BPA aus der App).
const UPS=['pocket'].map(r=>['https://bengbyte.github.io/'+r+'/','https://raw.githubusercontent.com/BenGbyte/'+r+'/main/']),APKS=['pocket/releases/download/latest/Pocket.apk'].map(x=>'https://github.com/BenGbyte/'+x),
APK=()=>!!(window.Capacitor&&NP()=='android'),UPP=()=>APK()?plug('LiveUpdate'):null;
const UP={st:'',L:[],b:0,full:null,v:0,nat:0,html:null,busy:0,last:0,auto:true,my:0,armed:0,dl:null,perm:0,cold:1};try{UP.auto=JSON.parse(localStorage.getItem('geldupd')||'{}').auto!==false}catch(e){}
/* APK: erst über den Android-Teil laden, sonst direkt (GitHub Pages erlaubt das). Fehlertext wird für die Meldung gemerkt. */
async function upFetch(u){let r;try{r=await fetch(u,{cache:'no-store'})}catch(e){throw new Error('Netzwerkfehler')}if(!r.ok)throw new Error(r.status==404?'Update-Seite nicht gefunden (404)':'HTTP '+r.status);return r.text()}
async function upGet(fl){fl=fl||'index.html';const q=fl+'?u='+Date.now();if(APK()){const P=UPP(),one=async u=>{if(UP.my){try{const d=(await P.get({url:u})).data;if(/const APPV=\d+/.test(d))return d}catch(e){}}const d=await upFetch(u);if(/const APPV=\d+/.test(d))return d;throw new Error('Unerwartete Antwort')};let ok=[],er=null;for(const U of UPS){const R=await Promise.allSettled(U.map(u=>one(u+q)));ok=R.filter(r=>r.status=='fulfilled').map(r=>r.value);if(ok.length)break;er=R[0].reason}if(!ok.length)throw er||new Error('Netzwerkfehler');const vv=h=>+((h.match(/const APPV=(\d+)/)||[])[1]||0);return ok.sort((x,y)=>vv(y)-vv(x))[0]}return upFetch(new URL('index.html',location.href).href.split('?')[0].replace(/index\.html$/,'')+q)}
/* Betas sehen nur Entwickler (oder wer schon eine Beta benutzt) */
const upBt=()=>DVK()||DEV()||BETA>0,upVN=(vn,b)=>vn+(b?' Beta '+b:''),
upPar=h=>{const g=(r,d)=>(h.match(r)||[])[1]||d;return{v:+g(/const APPV=(\d+)/,0),nat:+g(/NATV=(\d+)/,1),vn:g(/const VN='([\d.]+)'/,''),b:+g(/const BETA=(\d+)/,0),html:h,ok:h.length>50000&&h.includes('</html>')}},
/* eine der gefundenen Fassungen auswählen: danach laufen Laden und Installieren wie gewohnt */
upSet=x=>{UP.v=x.v;UP.vn=x.vn;UP.nat=x.nat;UP.html=x.html;UP.b=x.b;UP.st=APK()&&x.nat>UP.my?'apk':'new'};
const upN=()=>UP.vn&&(UP.vn!=VN||UP.b!=BETA)?'Version '+upVN(UP.vn,UP.b)+' ist da':'Ein Update ist da';
async function upCheck(man){if(UP.busy)return;if(PRB){if(man)toast('Im Testfenster gibt es keine Updates');return}if(!APK()&&location.protocol=='file:'){if(man)toast('Updates gibt es nur in der installierten App.');return}UP.busy=1;UP.st='chk';upUi();
try{if(APK()&&!UP.my){try{UP.my=(await UPP().info()).nat||0}catch(e){UP.my=0}}const h=await upGet();UP.last=Date.now();if(!/const APPV=\d+/.test(h))throw new Error('Unerwartete Antwort');
 const F=upPar(h),L=[];if(F.ok&&F.v>APPV)L.push(F);UP.full=F.ok?F:null;if(upBt()){try{const B=upPar(await upGet('beta.html'));if(B.ok&&B.b&&B.v>APPV&&B.v>F.v)L.push(B)}catch(e){/* gibt es gerade keine Beta, fehlt die Datei einfach */}}
 UP.L=L;if(L.length&&!L[0].b)upSet(L[0]);else{UP.st=L.length?'beta':'ok';UP.html=null}}catch(e){UP.st='off';UP.err=e&&e.message||''}UP.busy=0;upUi();
if(UP.cold&&!man){UP.cold=0;if((UP.st=='new'||UP.st=='apk')&&upPop())return}
const BX_=(UP.L||[]).find(x=>x.b);if(BX_&&(man||localStorage.getItem('geld_betan')!=BX_.v)){localStorage.setItem('geld_betan',BX_.v);if(UP.st=='beta'){toast('🧪 Version '+upVN(BX_.vn,BX_.b)+' ist da',()=>BPA.upb(BX_.v),'Ansehen');return}}
if(UP.st=='new'){if(!man&&UP.auto){UP.armed=1}else toast(upN(),()=>upApply(),'Aktualisieren')}else if(UP.st=='apk'){if(man||!UP.told){UP.told=1;toast('Neue App-Version (APK) nötig',()=>upApk(),'Laden')}}else if(man)toast(UP.st=='ok'?'Du hast die neueste Version.':'Update-Suche fehlgeschlagen'+(UP.err?': '+UP.err:'')+'.')}
async function upApply(){if(PRB||UP.st!='new')return;toast('Wird aktualisiert …');if(APK()){try{await UPP().install({html:UP.html,v:UP.v})}catch(e){toast('Update fehlgeschlagen');UP.st='';upUi()}return}
try{const r=await navigator.serviceWorker.getRegistration();if(r)await r.update()}catch(e){}setTimeout(()=>{if(UP.b){localStorage.removeItem('geld_full');localStorage.setItem('geld_beta',UP.v);location.href='beta.html'+APQ}else{localStorage.removeItem('geld_beta');if(BETA)localStorage.setItem('geld_full',UP.v>APPV?UP.v:1e9);/beta\.html$/.test(location.pathname)?location.href='./'+APQ:location.reload()}},300)}
/* gefundene Beta: erst zeigen, worum es geht, dann installieren */
Object.assign(BPA,{upb:v=>{const x=(UP.L||[]).find(q=>q.v==v);if(!x)return;vib();if(!x.b){upSet(x);UP.st=='apk'?upApk():upApply();return}openSheet(`<div class="shh"><div class="gr"></div><h4>🧪 Beta-Version</h4></div><div class="upp"><div class="upi">🧪</div><b>Version ${upVN(x.vn,x.b)}</b><p class="mu">Zum Ausprobieren: Hier kann noch etwas haken. Sichere vorher deine Daten. Sobald die fertige Version erscheint, bekommst du sie ganz normal als Update.</p><button class="go" data-a="upbi" data-v="${x.v}">Beta installieren</button><button class="cb" data-a="bak0">Daten sichern</button><button class="cb" data-a="sx">Später</button></div>`)},
upbi:v=>{const x=(UP.L||[]).find(q=>q.v==v);if(!x)return;closeSheet();setTimeout(()=>{upSet(x);UP.st=='apk'?upApk():upApply()},300)},bak0:()=>{vib();exSheet()},
/* Beta verlassen: die aktuelle Vollversion laden, auch wenn ihre Nummer kleiner ist */
upbx:async()=>{vib();if(PRB){toast('Im Testfenster gibt es keine Updates');return}toast('Vollversion wird geladen …');try{if(!UP.full)UP.full=upPar(await upGet());if(!UP.full.ok)throw 0;upSet(UP.full);UP.st='new';upApply()}catch(e){toast('Keine Verbindung')}}});

// ---- APK laden und installieren ----
async function upApk(){if(PRB)return;const P=UPP();if(!(P&&UP.my>=4)){upApkOld();return}if(UP.dl!=null)return;
 if(!upL){upL=1;try{P.addListener('apkProgress',e=>{UP.dl=e.p;const b=$('#upk');if(b)b.textContent='Wird geladen … '+e.p+' %'})}catch(e){}}
 UP.dl=0;upUi();try{const A=apkL();let r;for(let i=0;i<A.length;i++)try{r=await P.apk({url:A[i]+'?u='+Date.now()});break}catch(e){if(i==A.length-1||/notnewer/.test(String(e&&e.message||e)))throw e}UP.dl=null;upRes(r)}
 catch(e){UP.dl=null;const m=String(e&&e.message||e);toast(m.includes('notnewer')?'Die neue APK wird auf GitHub noch gebaut. Bitte in 1–2 Minuten erneut versuchen.':m.includes('invalid')?'Die geladene Datei ist keine gültige Pocket-APK.':'Download fehlgeschlagen – bitte erneut versuchen.');upUi()}}
function upRes(r){if(r&&r.state=='perm'){UP.perm=1;toast('Erlaube „Apps installieren“ für Pocket und kehre dann zurück.');}else{UP.perm=0;toast('Bitte im Android-Dialog auf „Aktualisieren“ tippen.')}upUi()}
document.addEventListener('visibilitychange',()=>{if(document.hidden||!UP.perm)return;const P=UPP();UP.perm=0;setTimeout(()=>P.apkInstall().then(upRes).catch(()=>toast('Update bitte erneut starten')),400)});
const upTxt=()=>({chk:'Suche nach Updates …',ok:'Du hast die neueste Version.',off:'Keine Verbindung.',new:'Ein Update ist verfügbar.',apk:'Dieses Update braucht eine neue App-Datei.'})[UP.st]||'';

// ---- wann gesucht und installiert wird ----
/* Automatisch: Wenn die App in den Hintergrund geht (Android) bzw. beim Zurückkommen ohne offenes Fenster (Web) */
const upIdle=()=>!$('#sh').classList.contains('open')&&!amt&&!(LK&&LK.auth);
document.addEventListener('visibilitychange',()=>{if(document.hidden){if(UP.armed&&APK()&&upIdle()){UP.armed=0;upApply()}return}
if(UP.armed&&!APK()&&upIdle()){UP.armed=0;upApply();return}if(Date.now()-UP.last>30*60e3)upCheck(0);if(Date.now()-RT.t>4*3600e3)fetchRates()});
setTimeout(()=>{upCheck(0);fetchRates()},2500);
try{if(APK()){const P=UPP();if(P&&P.ok)P.ok().catch(()=>{})}}catch(e){}
