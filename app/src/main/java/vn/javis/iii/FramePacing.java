package vn.javis.iii;

final class FramePacing {
    static int interval(boolean idle,boolean open,boolean screenOn,boolean saver,long sinceTouch) {
        if(!idle) return 0;
        if(!screenOn) return 1200;
        if(!open) return 800;
        if(sinceTouch<800) return saver?32:16;
        if(sinceTouch<2600) return saver?66:40;
        return saver?220:150;
    }
    static long delay(long now,long last,int interval) {
        return (last<0||now<last||interval<=0)?0:Math.max(0L,interval-(now-last));
    }
}
