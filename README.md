# Smart File Organizer (Java)

Java desktop version of Smart File Organizer, rebuilt from scratch with Swing + Maven.

## Features
- Scan selected folder and classify files (Images, Videos, PDFs, Documents, Archives, Code, Audio, Installers, Spreadsheets, Presentations, Others)
- Dry-run/preview table before moving
- Safe duplicate handling (`file (1).ext`)
- Undo last operation from JSON history
- Custom extension rules
- Optional auto-organize mode for new files (WatchService)
- Activity log + basic statistics panel

## Stack
- Java 17+
- Swing UI
- `java.nio.file` (Path/Files/WatchService)
- Jackson (JSON config/history)
- JUnit 5 tests

## Run
```bash
cd smart-file-organizer-java
mvn clean test
mvn exec:java -Dexec.mainClass="com.mert.sfo.Main"
```

If `exec:java` plugin is not configured in your IDE, run packaged jar:
```bash
mvn -DskipTests package
java -jar target/smart-file-organizer-1.0.0.jar
```

## Safety
- No deletes
- No silent overwrite
- Preview before bulk move
- Undo support with `data/history.json`

## Structure
```
smart-file-organizer-java/
  src/main/java/com/mert/sfo/
  src/test/java/com/mert/sfo/
  data/
  pom.xml
```
