package xyz.rynav.Renderer;

import xyz.rynav.Warc.ParseTask;

public class Userspace {

    private final Panel panel;

    private final ParseTask task;
    private final Thread parseThread;

    public Userspace(ParseTask task, Thread parseThread) {
        this.task = task;
        this.parseThread = parseThread;
        this.panel = new Panel(this.task, this.parseThread);
    }

    public void run(){
        panel.render();
    }
}
