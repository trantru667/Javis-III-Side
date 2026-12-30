package vn.javis.iii;

/** A session's physical pixel dimensions. Orientation is selected before creating its display. */
final class SideDisplayProfile {
    static final SideDisplayProfile PORTRAIT=new SideDisplayProfile("portrait",720,1280);
    static final SideDisplayProfile LANDSCAPE=new SideDisplayProfile("landscape",1280,720);
    final String key;
    final int width,height;
    private SideDisplayProfile(String key,int width,int height){this.key=key;this.width=width;this.height=height;}
    // Android ActivityInfo screenOrientation landscape, sensorLandscape, reverseLandscape, userLandscape.
    static SideDisplayProfile choose(String saved,int orientation){
        if("landscape".equals(saved))return LANDSCAPE;
        if("portrait".equals(saved))return PORTRAIT;
        return orientation==0||orientation==6||orientation==8||orientation==11?LANDSCAPE:PORTRAIT;
    }
    boolean matchesLogical(int w,int h,int rotation){return w==width&&h==height&&rotation==0;}
    /** Account for FIT_CENTER letterbox. Reject touches outside actual image, never clamp into it. */
    float[] map(float x,float y,int viewWidth,int viewHeight){
        if(viewWidth<=0||viewHeight<=0||!Float.isFinite(x)||!Float.isFinite(y))return null;
        float scale=Math.min((float)viewWidth/width,(float)viewHeight/height);
        float offsetX=(viewWidth-width*scale)/2f, offsetY=(viewHeight-height*scale)/2f;
        float dx=(x-offsetX)/scale,dy=(y-offsetY)/scale;
        return dx>=0&&dy>=0&&dx<width&&dy<height?new float[]{dx,dy}:null;
    }
}
