# First build checklist

- [ ] `java -version` reports Java 8.
- [ ] Generate the missing Gradle 4.9 wrapper launchers/JAR.
- [ ] Run `./gradlew setupDecompWorkspace`.
- [ ] Run `./gradlew genIntellijRuns` or `./gradlew eclipse`.
- [ ] Run `./gradlew build`.
- [ ] Launch `./gradlew runClient` and create a test world.
- [ ] Test core release, player bonding, G suit toggle, R/V/B abilities, N mind control, and Ctrl wall climb.
- [ ] Test filled/empty vial interactions with the Containment Vat.
- [ ] Test a dedicated server before publishing a release.

When a build fails, keep the full first exception and its `Caused by` block; old ForgeGradle dependencies can fail due to environment/repository changes.
