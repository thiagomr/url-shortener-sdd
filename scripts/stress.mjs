#!/usr/bin/env node

const args = new Map();

for (let index = 2; index < process.argv.length; index += 1) {
  const argument = process.argv[index];
  if (!argument.startsWith("--")) {
    throw new Error(`unexpected argument: ${argument}`);
  }
  args.set(argument.slice(2), process.argv[index + 1]);
  index += 1;
}

const baseUrl = args.get("base-url") ?? process.env.BASE_URL ?? "http://localhost:8080";
const linksCount = Number(args.get("links") ?? 5);
const duration = Number(args.get("duration") ?? 30);
const workers = Number(args.get("workers") ?? 10);
const listEvery = Number(args.get("list-every") ?? 20);

if (
  !Number.isInteger(linksCount) ||
  linksCount < 1 ||
  !Number.isFinite(duration) ||
  duration <= 0 ||
  !Number.isInteger(workers) ||
  workers < 1 ||
  !Number.isInteger(listEvery) ||
  listEvery < 1
) {
  throw new Error("--links, --duration, --workers, and --list-every must be positive");
}

const endpoint = (path) => `${baseUrl.replace(/\/$/, "")}${path}`;

async function createLinks() {
  const codes = [];
  for (let index = 0; index < linksCount; index += 1) {
    const response = await fetch(endpoint("/urls"), {
      method: "POST",
      headers: { "content-type": "application/json" },
      body: JSON.stringify({
        destination: `https://example.com/load-test/${index}`,
        name: `Load test link ${index}`,
      }),
    });
    if (response.status !== 201) {
      throw new Error(`create returned HTTP ${response.status}`);
    }
    codes.push((await response.json()).code);
  }
  return codes;
}

async function readOnce(codes, sequence) {
  const path = sequence % listEvery === 0
    ? "/urls?limit=100&offset=0"
    : `/${codes[Math.floor(Math.random() * codes.length)]}`;
  const expectedStatus = path.startsWith("/urls") ? 200 : 302;
  try {
    const response = await fetch(endpoint(path), { redirect: "manual" });
    return response.status === expectedStatus;
  } catch {
    return false;
  }
}

async function main() {
  const codes = await createLinks();
  console.log(`Created ${codes.length} links at ${baseUrl}`);

  const counts = { total: 0, successful: 0, failed: 0 };
  const stopAt = Date.now() + duration * 1000;
  let sequence = 0;

  async function worker() {
    while (Date.now() < stopAt) {
      sequence += 1;
      counts.total += 1;
      if (await readOnce(codes, sequence)) {
        counts.successful += 1;
      } else {
        counts.failed += 1;
      }
    }
  }

  await Promise.all(Array.from({ length: workers }, worker));
  console.log(
    `Read requests: ${counts.total}; successful: ${counts.successful}; ` +
      `failed: ${counts.failed}; duration: ${duration.toFixed(1)}s`,
  );
}

main().catch((error) => {
  console.error(error.message);
  process.exitCode = 1;
});
