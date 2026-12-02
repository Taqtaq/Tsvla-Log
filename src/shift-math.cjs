'use strict';
const ShiftMath = (() => {
  const DAY = 1440;
  const safe = Number.MAX_SAFE_INTEGER;
  function cents(value) {
    const s = String(value).trim();
    if (!/^\d{1,6}(?:[.,]\d{1,2})?$/.test(s)) throw new RangeError('Use a nonnegative amount with up to two decimal places');
    const [whole, fraction = ''] = s.split(/[.,]/);
    return Number(whole) * 100 + Number(fraction.padEnd(2, '0'));
  }
  function clock(value) {
    if (typeof value !== 'string' || !/^([01]\d|2[0-3]):[0-5]\d$/.test(value)) throw new RangeError('Use 24-hour HH:mm');
    const [h, m] = value.split(':').map(Number);
    return h * 60 + m;
  }
  function calculate({start, end, breakMinutes = 0, rateTet = 0, tipsTet = 0}) {
    const a = clock(start), b = clock(end);
    const duration = (b - a + DAY) % DAY;
    if (duration === 0 || !Number.isInteger(breakMinutes) || breakMinutes < 0 || breakMinutes >= duration) throw new RangeError('Invalid shift or break');
    if (![rateTet,tipsTet].every(v => Number.isSafeInteger(v) && v >= 0)) throw new RangeError('Use nonnegative integer tetri');
    const paidMinutes = duration - breakMinutes;
    if (rateTet > Math.floor((safe - 30) / paidMinutes)) throw new RangeError('Amount is too large');
    const wageTet = Math.floor((rateTet * paidMinutes + 30) / 60);
    const expectedTet = wageTet + tipsTet;
    if (!Number.isSafeInteger(expectedTet)) throw new RangeError('Amount is too large');
    return {paidMinutes, wageTet, tipsTet, expectedTet, endsNextDay: b < a};
  }
  function reconcile(expectedTet, receivedTet) {
    if (!Number.isSafeInteger(expectedTet) || expectedTet < 0) throw new RangeError('Invalid estimate');
    if (receivedTet == null) return {status:'unrecorded', deltaTet:null};
    if (!Number.isSafeInteger(receivedTet) || receivedTet < 0) throw new RangeError('Invalid receipt');
    const deltaTet=receivedTet-expectedTet;
    return {status:deltaTet===0 ? 'matched' : deltaTet<0 ? 'under' : 'over', deltaTet};
  }
  return Object.freeze({calculate,cents,reconcile});
})();
if (typeof module !== 'undefined' && module.exports) module.exports = ShiftMath;
