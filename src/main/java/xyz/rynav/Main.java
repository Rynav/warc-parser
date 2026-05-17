package xyz.rynav;

import xyz.rynav.Renderer.Application;

public class Main {

    private static Application application;
    private String filePath;

    public static void main(String[] args) {
        if(args.length != 0){
            Config.getInstance().setFilePath(args[0]);
        }

        application = new Application( 1270, 786, "Warc Parser");
        application.run();
    }
}