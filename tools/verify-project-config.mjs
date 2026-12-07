import { readFileSync } from "node:fs";

const android = readFileSync("app/build.gradle.kts", "utf8");
const workflow = readFileSync(".github/workflows/android.yml", "utf8");
const requiredAbis = ["armeabi-v7a", "arm64-v8a", "x86", "x86_64"];
const missing = requiredAbis.filter((abi) => !android.includes(abi));
if (missing.length) throw new Error(`Android ABI configuration is missing: ${missing.join(", ")}`);
if (!android.includes("minSdk = 24")) throw new Error("Android minimum API must remain 24.");
if (!android.includes("targetSdk = 36")) throw new Error("Android target API must remain 36.");
for (const arch of ["x86", "x86_64", "ARM64"]) {
  if (!workflow.includes(`name: ${arch}`)) {
    throw new Error(`Windows workflow matrix is missing ${arch}.`);
  }
}
console.log("Project configuration verified: Android API/ABIs and Windows build matrix.");
