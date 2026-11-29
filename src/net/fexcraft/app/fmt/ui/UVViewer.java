package net.fexcraft.app.fmt.ui;

import net.fexcraft.app.fmt.FMT;
import net.fexcraft.app.fmt.polygon.uv.Face;
import net.fexcraft.app.fmt.polygon.uv.NoFace;
import net.fexcraft.lib.common.math.RGB;

import static net.fexcraft.app.fmt.settings.Settings.GENERIC_BACKGROUND_0;
import static net.fexcraft.app.fmt.settings.Settings.GENERIC_BACKGROUND_1;
import static net.fexcraft.app.fmt.ui.FMTInterface.EDITOR_CONTENT;

/**
 * @author Ferdinand Calo' (FEX___96)
 */
public class UVViewer extends Frame {

    public static Face SELECTED = NoFace.NONE;
    protected boolean minimized;

    public UVViewer(){
        size(800, 600);
        pos((FMT.SCALED_WIDTH - w) * 0.5f, (FMT.SCALED_HEIGHT - h) * 0.5f);
        color(GENERIC_BACKGROUND_0.value);
        border(RGB.BLACK);
    }

    @Override
    public Element show(){
        FMT.UI.setFrameOnTop(this);
        minimize(false);
        return super.show();
    }

    @Override
    public void init(Object... args){
        add(new Element().size(w - 29, 29).color(GENERIC_BACKGROUND_1.value)
            .onclick(ci -> FMT.UI.setFrameOnTop(this))
            .translate("uvviewer.title").text_autoscale());
        elements.get(0).add(new Element().hoverable(true).texture("icons/component/size")
            .size(28, 28).pos(w - 29, 1).onclick(ci -> minimize(!minimized)));
    }

    public void minimize(boolean bool){
        minimized = bool;
        if(minimized){
            size(800, 30);
        }
        else {
            size(800, 600);
        }
        recompile();
    }

}
