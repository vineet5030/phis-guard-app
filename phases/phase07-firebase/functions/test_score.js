const assert = require("assert");
const { scoreFor } = require("./score");
assert.strictEqual(scoreFor(0, 0), 0);
assert.strictEqual(scoreFor(1, 0), 0.75);
assert.strictEqual(scoreFor(2, 0), 0.88);
assert.strictEqual(scoreFor(5, 0), 0.95);
assert.strictEqual(scoreFor(2, 2), 0);
console.log("score tests passed");
