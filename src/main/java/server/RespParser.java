package server;

import java.io.ByteArrayOutputStream;
import java.io.EOFException;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

public class RespParser {
    private final InputStream input;

    public RespParser(InputStream input) {
        this.input = input;
    }

    // TODO: Write a comprehensible explanation for this method and its body
    private String readLine() throws IOException {
        // Initialize buffer
        ByteArrayOutputStream byteArray = new ByteArrayOutputStream();
        int inputBytes;
        boolean newlineFlag = false;

        OUTER:
        while ((inputBytes = input.read()) != -1) {

            // Did we encounter a Carriage Return (CR -> \r)?
            if (inputBytes == 13) {
                switch (inputBytes = input.read()) {

                    // Is the next byte the Line Feed (LF -> \n)?
                    case 10 -> {
                        newlineFlag = true;
                        break OUTER;    // Break out of the loop instead of just the switch statement
                    }

                    // Did the input stream end before the CRLF could be completed?
                    case -1 -> throw new EOFException("Stream ended before CRLF is completed.");

                    // Throw an exception all of the above are no
                    default -> throw new IOException("Unexpected input after new line backslash r.");
                }
            }

            // Write the byte into the buffer
            byteArray.write(inputBytes);
        }

        // Did we encounter the full CRLF string?
        if (newlineFlag) return byteArray.toString(StandardCharsets.US_ASCII);

        // If not, is the buffer empty?
        else if (byteArray.size() == 0) return null;

        // If not, throw an exception
        else throw new EOFException("End of file before a new line is encountered");
    }

    // General helper to read length
    private int parseLengthHeader(String line) throws IOException {
        int length;

        return switch (line.charAt(0)) {
            case '*','$' -> {
                length = Integer.parseInt(line.substring(1));
                if (length < -1) throw new IOException("Invalid length, length must be >= -1.");
                /*
                TODO: add a case to handle extremely large array length to prevent
                resource exhaustion.
                */ 
                yield length;
            }
            default -> throw new IOException("Length not found.");
        };
    }

    private String checkLine(String line, char prefix) throws IOException {
        if (line == null) throw new EOFException("Unexpected EOF before header.");
        if (line.isEmpty()) throw new IOException("Line to read is empty.");
        if (line.charAt(0) != prefix) 
            throw new IOException("Expected prefix " + prefix + ". Got prefix " + line.charAt(0) + " instead.");
        return line;
    }

    private int readArrayLength() throws IOException {
        String line = checkLine(readLine(), '*');
        return parseLengthHeader(line);
    }

    private String readBulkString() throws IOException {
        String line = checkLine(readLine(), '$');
        int stringLength = parseLengthHeader(line);

        if (stringLength == -1) return null;

        // Read exactly stringLength number of bytes, regardless of newLine
        byte[] bulkArray = input.readNBytes(stringLength);

        if (bulkArray.length != stringLength) throw new EOFException("End of file before payload was complete.");

        switch (input.read()) {
            // 13 = '\r'
            case 13 -> {
                switch (input.read()) {
                    // 10 = '\n'
                    case 10 -> {
                        return new String(bulkArray, StandardCharsets.UTF_8);
                    }
                    case -1 -> throw new EOFException("Unexpected EOF.");
                    default -> throw new IOException("Terminator is invalid.");
                }
            }
            case -1 -> throw new EOFException("Stream ended before CRLF is completed.");
            default -> throw new IOException("Expected carriage return.");
        }
    }

    public List<String> readArray() throws IOException {
        int arrayLength = readArrayLength();

        // array is null
        if (arrayLength == -1) return null;

        // array is empty
        if (arrayLength == 0) return new ArrayList<>();

        List<String> stringList = new ArrayList<>(arrayLength);
        while (stringList.size() < arrayLength) {
            stringList.add(readBulkString());
        }
        return stringList;
    }
}