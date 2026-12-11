// Same curve as the app (NumberLists.reportScore): 1 net report 0.75, 2 -> 0.88, 3+ -> 0.95.
// Each "not spam" cancels one "spam".
function scoreFor(spam, notSpam) {
  const net = spam - notSpam;
  if (net <= 0) return 0;
  if (net === 1) return 0.75;
  if (net === 2) return 0.88;
  return 0.95;
}
module.exports = { scoreFor };
