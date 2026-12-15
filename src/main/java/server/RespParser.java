package server;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;

public class RespParser {
    private final InputStream input;

    public RespParser(InputStream input) {
        this.input = input;
    }

    private String readLine() throws IOException {
        ByteArrayOutputStream byteArray = new ByteArrayOutputStream();
        int inputBytes;
        while ((inputBytes = input.read()) != -1 && !Integer.toString(inputBytes).contains("\r\n")) {
            byteArray.write(inputBytes);
        }

        return byteArray.toString();
    }
}