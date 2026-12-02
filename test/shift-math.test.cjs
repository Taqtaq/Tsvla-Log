const test = require('node:test');
const assert = require('node:assert/strict');
const {calculate,cents,reconcile}=require('../src/shift-math.cjs');
test('day shift with unpaid break and tips',()=>{
  assert.deepEqual(calculate({start:'09:00',end:'17:00',breakMinutes:30,rateTet:800,tipsTet:1200}),
    {paidMinutes:450,wageTet:6000,tipsTet:1200,expectedTet:7200,endsNextDay:false});
});
test('overnight shift',()=>{
  const x=calculate({start:'22:00',end:'02:00',breakMinutes:30,rateTet:800});
  assert.equal(x.paidMinutes,210); assert.equal(x.expectedTet,2800); assert.equal(x.endsNextDay,true);
});
test('rounds half a tetri up per shift',()=>assert.equal(calculate({start:'09:00',end:'09:30',rateTet:1}).wageTet,1));
test('free rates and zero payments are valid',()=>{
  assert.equal(calculate({start:'09:00',end:'09:10'}).expectedTet,0);
  assert.deepEqual(reconcile(0,0),{status:'matched',deltaTet:0});
});
test('rejects ambiguous 24-hour shift, breaks, invalid clock and fractional money',()=>{
  for(const x of [{end:'09:00'},{breakMinutes:60},{breakMinutes:-1},{end:'24:01'},{rateTet:1.5},{tipsTet:-1},{rateTet:Number.MAX_SAFE_INTEGER}])
    assert.throws(()=>calculate({start:'09:00',end:'10:00',...x}),RangeError);
});
test('parses text into tetri without floating point',()=>{
  assert.equal(cents('8,05'),805); assert.equal(cents('0.1'),10); assert.equal(cents('0'),0);
  for(const x of ['-1','1e3','1.005','','Infinity']) assert.throws(()=>cents(x),RangeError);
});
test('a missing receipt is not a zero receipt',()=>{
  assert.deepEqual(reconcile(5000,null),{status:'unrecorded',deltaTet:null});
  assert.deepEqual(reconcile(5000,0),{status:'under',deltaTet:-5000});
  assert.deepEqual(reconcile(5000,6000),{status:'over',deltaTet:1000});
});
