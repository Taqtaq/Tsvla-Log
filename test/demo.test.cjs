const test=require('node:test');
const assert=require('node:assert/strict');
const {readFileSync}=require('node:fs');
const vm=require('node:vm');
const html=readFileSync(new URL('file://'+__dirname+'/../prototype/demo.html'),'utf8');
const script=html.split('<script>')[1].split('</script>')[0];
function load(storage) {
  const mk=()=>({style:{},value:'',textContent:'',replaceChildren(){},append(){},checkValidity(){return true;}});
  const elements=Object.fromEntries([...html.matchAll(/id="([^"]+)"/g)].map(([,id])=>[id,mk()]));
  const document={getElementById:id=>elements[id],createElement:mk};
  vm.runInNewContext(script,{document,localStorage:{getItem:k=>storage.get(k),setItem:(k,v)=>storage.set(k,v)}});
  return elements;
}
test('prototype adds an overnight shift, reconciles a receipt and restores saved state',()=>{
  const storage=new Map([['shiftpay-v1','[]']]);
  let el=load(storage);
  el.date.value=el.month.value+'-15'; el.job.value='Cafe'; el.start.value='22:00'; el.end.value='02:00'; el.pause.value='30'; el.rate.value='8'; el.bonus.value='2';
  el.form.onsubmit({preventDefault(){}});
  assert.equal(el.pay.textContent,'30 GEL'); assert.equal(el.count.textContent,1);
  el.received.value='25'; el.saveReceived.onclick();
  assert.match(el.reconciled.textContent,/5 GEL/);
  el=load(storage);
  assert.equal(el.pay.textContent,'30 GEL'); assert.equal(el.received.value,'25');
  el.received.value='0'; el.saveReceived.onclick();
  assert.match(el.reconciled.textContent,/30 GEL/);
  el.received.value=''; el.saveReceived.onclick();
  assert.match(el.reconciled.textContent,/ещё не записана/);
  assert.equal(storage.get('shiftpay-v1'),'[]');
});
test('repeat uses the previous hourly rate and never copies tips',()=>{
  const storage=new Map(); const el=load(storage);
  el.date.value=el.month.value+'-01'; el.job.value='Cafe'; el.start.value='08:00'; el.end.value='13:00'; el.pause.value='30'; el.rate.value='9.25'; el.bonus.value='20';
  el.form.onsubmit({preventDefault(){}});
  el.repeat.onclick();
  assert.equal(el.job.value,'Cafe');
  assert.equal(el.rate.value,9.25);
  assert.equal(el.bonus.value,'0');
});
