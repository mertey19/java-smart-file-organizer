# Build EXE (Java)

Use `jpackage` (JDK 17+):

```bash
cd smart-file-organizer-java
mvn -DskipTests package
jpackage ^
  --input target ^
  --name SmartFileOrganizer ^
  --main-jar smart-file-organizer-1.0.0.jar ^
  --main-class com.mert.sfo.Main ^
  --type exe ^
  --dest dist
```

Output installer will be in `dist/`.
