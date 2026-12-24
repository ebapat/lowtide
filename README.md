# Low Tide

A turn-based beachcomber game where you collect shells and reach your rowboat before the tide comes in.

## Compile

```
javac *.java
```

## Run

```
java Main.java
```

## Tests

```
javac -cp junit-platform-console-standalone-1.14.3.jar *.java
java -jar junit-platform-console-standalone-1.14.3.jar execute -cp . --scan-class-path
```

## Note

Keep every file in the top folder: all the `.java` files and the JUnit jar.
