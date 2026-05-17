package xyz.rynav.Renderer;

import imgui.*;
import imgui.flag.*;
import org.lwjgl.PointerBuffer;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.util.nfd.NFDFilterItem;
import xyz.rynav.Config;
import xyz.rynav.Warc.ParseTask;
import xyz.rynav.Warc.Parser;
import xyz.rynav.Warc.WarcRecord;

import java.nio.file.Path;
import java.util.List;

import static org.lwjgl.util.nfd.NativeFileDialog.*;

public class Panel {

    private float splitRatio = 0.3f;

    private boolean isDemoWindowOpen = false;

    private Parser parser = null;
    private List<WarcRecord> records = null;
    private final ParseTask task;
    private Thread parseThread;

    private WarcRecord selectedRecord = null;

    private String filePath = null;

    public Panel(ParseTask task, Thread parseThread) {
        this.task = task;
        this.parseThread = parseThread;
        this.filePath = Config.getInstance().getFilePath();
    }

    public void render(){
        renderMenuBar();
        renderPanel();
        if(isDemoWindowOpen) {
            ImGui.showDemoWindow();
        }
    }

    private void renderMenuBar(){
        if(ImGui.beginMainMenuBar()){
            if(ImGui.beginMenu("File")){
                if(ImGui.menuItem("Open file", "CMD+O")){ openFilePicker(); }
                if(ImGui.menuItem("Toggle Demo Window", "CMD+O")){ isDemoWindowOpen = !isDemoWindowOpen;  }
                if(ImGui.menuItem("Quit", "CMD+Q")){ System.exit(0); }
                ImGui.endMenu();
            }

            float fps = ImGui.getIO().getFramerate();
            String fpsStr = String.format("%.1f FPS %.2f ms", fps, 1000.0f / fps);
            ImGui.setCursorPosX(ImGui.getContentRegionAvailX() - ImGui.calcTextSizeX(fpsStr));
            ImGui.textDisabled(fpsStr);

            ImGui.endMainMenuBar();
        }
    }

    private void renderPanel(){
        ImVec2 pos = ImGui.getMainViewport().getPos();
        ImVec2 size = ImGui.getMainViewport().getSize();

        float menuBarHeight = ImGui.getFrameHeight();

        float panelPosY = pos.y + menuBarHeight;
        float panelHeight = size.y - menuBarHeight;

        float leftWidth = size.x * splitRatio;
        float rightWidth = size.x - leftWidth;

        final int flags = ImGuiWindowFlags.NoResize
                | ImGuiWindowFlags.NoMove
                | ImGuiWindowFlags.NoCollapse
                | ImGuiWindowFlags.NoBringToFrontOnFocus
                | ImGuiWindowFlags.NoTitleBar;

        ImGui.setNextWindowPos(pos.x, panelPosY, ImGuiCond.Always);
        ImGui.setNextWindowSize(leftWidth, panelHeight, ImGuiCond.Always);

        inspectorPanel(flags);

        ImGui.setNextWindowPos(pos.x + leftWidth, panelPosY, ImGuiCond.Always);
        ImGui.setNextWindowSize(rightWidth, panelHeight, ImGuiCond.Always);

        contentPanel(flags);


    }
    private void inspectorPanel(final int flags){
        if(ImGui.begin("##Inspector", flags)){
            ImGui.text("Selected file: ");
            ImGui.sameLine();
            String filename = filePath == null ? "" : Path.of(filePath).getFileName().toString();
            ImGui.text(filename);
            if(filename.isBlank()) ImGui.beginDisabled();
            if(ImGui.button("Parse")) {
                startParsing();
                ImGui.openPopup("Parsing");
            }
            if(filename.isBlank()) ImGui.endDisabled();

            if(ImGui.beginPopupModal("Parsing", null, ImGuiWindowFlags.AlwaysAutoResize)){
                ImGui.text(task.statusMessage);
                ImGui.sameLine();
                ImGui.text(String.format("Found %d entries", task.progress.get()));
                ImGui.progressBar(-1f * (float) ImGui.getTime(), new ImVec2(-1f, 0.0f), "Parsing..");
                if(task.finished.get()){
                    ImGui.closeCurrentPopup();
                }
                ImGui.endPopup();
            }

        }

        ImGui.end();
    }

    private void contentPanel(final int flags){
        if(ImGui.begin("##ContentPanel", flags)){
            if(ImGui.beginTabBar("##ContentBar")) {
                contentTablePanel();
                contentFilePanel();
                hexPanel();
                ImGui.endTabBar();
            }
        }
        ImGui.end();
    }

    private void contentTablePanel(){
        if (ImGui.beginTabItem("Files Table")) {
            if (ImGui.beginTable("t", 4, ImGuiTableFlags.Borders | ImGuiTableFlags.ScrollY | ImGuiTableFlags.Resizable )) {
                ImGui.tableSetupColumn("Idx");
                ImGui.tableSetupColumn("URI");
                ImGui.tableSetupColumn("Content-Length");
                ImGui.tableSetupColumn("Content-Type");
                ImGui.tableHeadersRow();

                if (records != null) {

                    ImGuiListClipper clipper = new ImGuiListClipper();
                    clipper.begin(records.size());

                    while (clipper.step()) {
                        for (int i = clipper.getDisplayStart(); i < clipper.getDisplayEnd(); ++i) {
                            WarcRecord wrc = records.get(i);

                            ImGui.tableNextRow();
                            ImGui.tableSetColumnIndex(0);
                            ImGui.text(String.valueOf(i));
                            ImGui.tableSetColumnIndex(1);

                            if (ImGui.selectable(wrc.getHeaders().get("WARC-Target-URI") + "##" + i, wrc == selectedRecord, ImGuiSelectableFlags.SpanAllColumns)) {
                                selectedRecord = wrc;
                            }

                            ImGui.tableSetColumnIndex(2);
                            ImGui.text(wrc.getHeaders().get("Content-Length"));

                            ImGui.tableSetColumnIndex(3);
                            ImGui.text(wrc.getHeaders().get("Content-Type"));

                        }
                    }
                }
                ImGui.endTable();
            }
            ImGui.endTabItem();
        }
    }

    private void contentFilePanel(){
        if (ImGui.beginTabItem("File Content")) {
            if(selectedRecord == null) return;

            ImGui.text(selectedRecord.getHeaders().get("WARC-Target-URI"));
            ImGui.text(selectedRecord.getHeaders().get("Content-Length"));
            ImGui.text(selectedRecord.getHeaders().get("Content-Type"));


            ImGui.endTabItem();
        }
    }

    private void hexPanel(){
        if(ImGui.beginTabItem("Hex Panel")) {
            ImGui.endTabItem();
        }
    }

    private void openFilePicker(){
        String result = null;

        try(MemoryStack stack = MemoryStack.stackPush()) {
            NFDFilterItem.Buffer filterItem = NFDFilterItem.malloc(2, stack);
            filterItem.get(0).name(stack.UTF8("Warc Files")).spec(stack.UTF8("gz,warc"));
            filterItem.get(1).name(stack.UTF8("All Files")).spec(stack.UTF8("*"));

            PointerBuffer outPath = stack.mallocPointer(1);

            int status = NFD_OpenDialog(outPath, filterItem, (CharSequence) null);
            if(status == NFD_OKAY){
                result = outPath.getStringUTF8();
                NFD_FreePath(outPath.get(0));
            }else if(status == NFD_CANCEL){
            }else{
                System.out.println("NFD ERROR " + NFD_GetError());
            }
        }
        this.filePath = result;
    }

    private void startParsing(){
        if(task.running.get()) return;

        records = null;
        selectedRecord = null;
        task.progress.set(0);
        task.finished.set(false);
        task.statusMessage = "Starting...";

        parser = new Parser(this.filePath, this.task);

        parseThread = new Thread(() -> {
            records = parser.parseFile();
        });

        parseThread.setDaemon(true);
        parseThread.start();
    }

    public void setFilePath(String filePath){
        this.filePath = filePath;
    }
}
