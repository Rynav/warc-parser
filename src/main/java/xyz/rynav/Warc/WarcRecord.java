package xyz.rynav.Warc;

import java.util.Map;

public class WarcRecord implements Comparable<WarcRecord> {
    private long offset;
    private String recordId;
    private Map<String, String> headers;

    public volatile byte[] body = null;
    public volatile boolean loading = false;

    public WarcRecord(long offset, String recordId, Map<String, String> headers) {
        this.offset = offset;
        this.recordId = recordId;
        this.headers = headers;
    }

    public Map<String, String> getHeaders() {
        return headers;
    }

    @Override
    public int compareTo(WarcRecord o) {
        return CharSequence.compare(headers.get("WARC-Target-URI"), o.getHeaders().get("WARC-Target-URI"));
    }
    public boolean isLoaded() {return body != null;}
}
