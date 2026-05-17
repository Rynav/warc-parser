package xyz.rynav.Warc;

import java.io.*;
import java.nio.file.Path;
import java.util.*;
import java.util.zip.GZIPInputStream;

public class Parser {

    private final static String WARC_HEADER_VERSION = "WARC/";

    private final ParseTask task;

    private PushbackInputStream stream;

    public Parser(String filePath, ParseTask task) {
        this.task = task;
        try {
            InputStream stream = new BufferedInputStream(new FileInputStream(Path.of(filePath).toFile()), 64*1024);

            PushbackInputStream pb = new PushbackInputStream(stream, 2);

            int b1 = pb.read(), b2 = pb.read();

            pb.unread(b2);
            pb.unread(b1);

            if(b1 == 0x1f && b2 == 0x8b){
                this.stream = new PushbackInputStream(new GZIPInputStream(pb), 2);
            }else{
                this.stream = pb;
            }
        } catch(IOException e){
            e.printStackTrace();
        }

    }

    public WarcRecord readNext() throws IOException {

        consumeBlankLines();
        if(isEOF()) return null;

        String version = readVersionLine();
        Map<String, String> headers = readHeaders();
        byte[] content = readContent(headers);
        consumeTermination();

        return new WarcRecord(1, getWarcId(headers.get("WARC-Warcinfo-ID")), headers);
    }

    public List<WarcRecord> parseFile() {
        List<WarcRecord> records = new ArrayList<>();
        task.running.set(true);
        task.finished.set(false);
        task.errorMessage = null;
        try{
            WarcRecord record;
            int counter = 0;
           while((record = readNext()) != null){
               records.add(record);
               counter++;
               if (counter % 1000 == 0) {
                   System.out.printf("Record %d — type=%s uri=%s bodyLen=%d%n",
                           counter,"1", record.getHeaders().get("WARC-Target-URI"), Integer.parseInt (record.getHeaders().getOrDefault("Content-Length", "0")));
               }
               task.progress.set(task.progress.get() + 1);
           }
            task.statusMessage = "Finished!";
        }catch(IOException e){
            System.out.println(e);
            System.out.println("Error while reading file");
        } finally{
            task.running.set(false);
            task.finished.set(true);
        }
        //Collections.sort(records);
        return records;
    }

    public String readVersionLine() throws IOException {
        String line = readLine();
        if (!line.startsWith(WARC_HEADER_VERSION)) {
            throw new IOException("Not a WARC record at this position");
        }
        return line;
    }

    private Map<String, String> readHeaders() throws IOException {
        Map<String, String> headers = new LinkedHashMap<>();
        String line;
        while(!(line = readLine()).isBlank()){
            int colIdx = line.indexOf(':');
            String key = line.substring(0, colIdx);
            String value = line.substring(colIdx + 2);
            headers.put(key, value);
        }
        return headers;
    }

    private byte[] readContent(Map<String, String> headers) throws IOException {
        int contentLen = Integer.parseInt(headers.get("Content-Length"));
        byte[] content = new byte[contentLen];
        int read = 0;
        while(read < contentLen){
            int n = stream.read(content, read, contentLen - read);
            if (read == -1) throw new IOException("Unexpected end of file in record body!");
            read += n;
        }
        return content;
    }

    private void consumeTermination() throws IOException{
        byte[] terminator = new byte[4];
        int read = 0;
        while(read < 4){
            int n = stream.read(terminator, read, 4 - read);
            if(n==-1) break;
            read += n;
        }
    }

    private void consumeBlankLines() throws IOException{
        int b;
        while((b = stream.read()) != -1){
            if(b != '\r' && b != '\n'){
                stream.unread(b);
                return;
            }
        }
    }

    private String readLine() throws IOException {
        StringBuilder sb = new StringBuilder();
        int b;
        while ((b = stream.read()) != -1) {
            if (b == '\r') { stream.read(); break; }
            if (b == '\n') break;
            sb.append((char) b);
        }
        return sb.toString();
    }

    private boolean isEOF() throws IOException {
        int b = stream.read();
        if(b == -1) return true;
        stream.unread(b);
        return false;
    }

    private String getWarcId(String warcUrnUUID){
        return warcUrnUUID.replace("<urn:uuid:", "").replace(">", "");
    }
}
