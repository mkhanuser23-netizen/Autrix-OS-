import { test } from "node:test";
import assert from "node:assert/strict";
import { describeContext, rateLimited, SYSTEM_PROMPT } from "./server.mjs";

test("only known context fields are forwarded", () => {
  const text = describeContext({ driving: true, fuelPercent: 41.6, secret: "x", location: "24.4,54.3" });
  assert.equal(text, "Driver is driving. Live fuel level: 42%.");
});

test("rate limit kicks in after 20 requests a minute", () => {
  for (let i = 0; i < 20; i++) assert.equal(rateLimited("ip-a", 1000 + i), false);
  assert.equal(rateLimited("ip-a", 2000), true);
  assert.equal(rateLimited("ip-a", 70_000), false);
});

test("system prompt forbids guessing vehicle data", () => {
  assert.match(SYSTEM_PROMPT, /never guess/);
});
