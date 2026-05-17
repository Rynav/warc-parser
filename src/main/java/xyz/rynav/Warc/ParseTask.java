package xyz.rynav.Warc;

import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;

public class ParseTask {
    public final AtomicInteger progress = new AtomicInteger(0);
    public final AtomicBoolean running =  new AtomicBoolean(false);
    public final AtomicBoolean finished = new AtomicBoolean(false);

    public volatile String statusMessage = "Idle";
    public volatile String errorMessage = null;

}
