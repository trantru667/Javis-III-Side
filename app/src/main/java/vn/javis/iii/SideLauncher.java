package vn.javis.iii;

import android.app.Activity;
import android.app.ActivityOptions;
import android.app.AlertDialog;
import android.content.ComponentName;
import android.content.Intent;
import android.content.pm.ActivityInfo;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.hardware.display.DisplayManager;
import android.net.Uri;
import android.provider.Settings;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.TextView;
import java.text.Collator;
import java.text.Normalizer;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.Locale;
import java.util.regex.Pattern;

import static vn.javis.iii.FloatSession.*;

/** A local launcher in the chat drawer. The original runtime owns the display, not this dialog. */
final class SideLauncher {
    private final Activity activity;
    private final SideTarget chat;
    private final Host host;
    private final Object previous;
    private AlertDialog progress;
    private boolean started;
    private boolean aborted;
    private boolean standard;
    private SideLauncher(Activity a, SideTarget chosen, Host h, Object prior) {
        activity=a; chat=chosen; host=h; previous=prior;
    }
    static void show(Activity a, SideTarget chosen) {
        if (!current(a,chosen)) return;
        if (ShizukuDisplayPanel.active()) { ShizukuDisplayPanel.reveal(a); return; }
        Host h=touchHost();
        if (!h.enabled()) {
            toast("Bật Cài đặt → Công cụ → Màn hình ảo chạy nền rồi mở lại.");
            return;
        }
        if (h.inputService()==null && !Settings.canDrawOverlays(a)) {
            SideUi.builder(a).setTitle("Quyền hiển thị")
                .setMessage("Bật Trợ năng cho Javis III để điều khiển bằng tay, hoặc cấp quyền hiển thị trên ứng dụng khác để xem.")
                .setPositiveButton("Trợ năng",(d,w)->settings(a,new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)))
                .setNeutralButton("Cửa sổ nổi",(d,w)->settings(a,new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                        Uri.parse("package:"+a.getPackageName()))))
                .setNegativeButton("Để sau",null).show();
            return;
        }
        Object token;
        synchronized(h.lock()) { token=h.token(); }
        if (h.running()) {
            try { if (restoreRunning(chosen)) return; }
            catch (RuntimeException unavailable) { toast("Chưa thể hiện lại cửa sổ.");return; }
            toast("Agent đang chạy. Hãy chờ tác vụ kết thúc trước khi đổi ứng dụng.");
            return;
        }
        SideLauncher launcher=new SideLauncher(a,chosen,h,token);
        if (token==null) { launcher.pick(); return; }
        if (!parked()) {
            toast("Màn hình ảo đang bận. Thử lại sau khi tác vụ kết thúc.");
            return;
        }
        if (!owns(chosen,token)) {
            SideUi.builder(a).setTitle("Phiên của cuộc trò chuyện khác")
                .setMessage("Quay lại chat đã mở màn hình để tiếp tục. Đóng phiên sẽ kết thúc màn hình ảo đó.")
                .setNegativeButton("Giữ nguyên", null)
                .setPositiveButton("Đóng phiên cũ",(d,w)->launcher.closePrevious()).show();
            return;
        }
        SideUi.builder(a).setTitle("Màn hình ảo")
            .setItems(new String[]{"Hiện lại cửa sổ","Mở ứng dụng khác","Đóng phiên"},(d,w)->{
                if (w==0) launcher.launch(null);
                if (w==1) launcher.pick();
                if (w==2) launcher.closePrevious();
            }).setNegativeButton("Hủy",null).show();
    }
    private void closePrevious() {
        if (!current(activity,chat) || host.running() || !closeIdle(previous)) toast("Phiên đã thay đổi hoặc đang bận.");
        else if (StandardDisplay.guarded()) StandardDisplay.requestExit();
    }
    private static void settings(Activity a,Intent intent) {
        try { a.startActivity(intent); } catch(RuntimeException e) { toast("Mở Cài đặt Android để cấp quyền cho Javis III."); }
    }

    private static final Pattern DIACRITICS=Pattern.compile("\\p{M}+");
    private static String key(String value) {
        return DIACRITICS.matcher(Normalizer.normalize(value.toLowerCase(Locale.ROOT), Normalizer.Form.NFD))
                .replaceAll("").replace('đ','d').trim();
    }
    private static final class Item {
        final String name,search;
        final ComponentName component;
        Item(ComponentName component, String label) { this.component=component; name=label; search=key(label); }
        Item(ActivityInfo info, String label) {
            component=new ComponentName(info.packageName,info.name);
            name=label.replace('\n',' ').replace('\r',' ').trim();
            search=key(name+" "+info.packageName);
        }
    }
    private ArrayList<Item> entries() {
        PackageManager pm=activity.getPackageManager();
        ArrayList<Item> items=new ArrayList<>();
        HashSet<ComponentName> seen=new HashSet<>();
        Intent query=new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER);
        for (ResolveInfo ri : pm.queryIntentActivities(query,0)) {
            ActivityInfo info=ri.activityInfo;
            if (info==null || !info.enabled || !info.exported ||
                    info.packageName.equals(activity.getPackageName()) ||
                    info.packageName.equals("vn.javis.iii") || info.packageName.equals("vn.javis.iii.side")) continue;
            try {
                Item item=new Item(info,ri.loadLabel(pm).toString());
                if (seen.add(item.component)) items.add(item);
            } catch(RuntimeException removed) { /* uninstalled during query */ }
        }
        Collator order=Collator.getInstance();
        items.sort((x,y)->order.compare(x.name,y.name));
        return items;
    }
    private void pick() {
        if (!current(activity,chat)) return;
        SideUi ui=new SideUi(activity);
        LinearLayout view=new LinearLayout(ui.context());
        view.setOrientation(LinearLayout.VERTICAL);
        int dp=Math.round(activity.getResources().getDisplayMetrics().density*16);
        view.setPadding(dp,dp/2,dp,0);
        EditText search=new EditText(ui.context());
        search.setHint("Tìm ứng dụng hoặc tên gói");
        search.setSingleLine(true);
        search.setTextColor(ui.text);search.setHintTextColor(ui.muted);
        search.setBackground(ui.rounded(ui.inset,18,false));search.setPadding(dp,dp/2,dp,dp/2);
        search.setEnabled(false);
        view.addView(search,-1,-2);
        LinearLayout modeRow=new LinearLayout(ui.context());
        modeRow.setGravity(android.view.Gravity.CENTER_VERTICAL);
        TextView modeTitle=ui.label("Chế độ",14,true);
        modeRow.addView(modeTitle,new LinearLayout.LayoutParams(0,-2,1));
        android.widget.Spinner modes=new android.widget.Spinner(ui.context(),android.widget.Spinner.MODE_DROPDOWN);
        String[] backendNames={"Root / LSPosed","Android · thử nghiệm","Shizuku · ADB"};
        android.widget.ArrayAdapter<String> backendAdapter=new android.widget.ArrayAdapter<>(ui.context(),android.R.layout.simple_spinner_item,backendNames);
        backendAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        modes.setAdapter(backendAdapter);
        modes.setBackground(ui.rounded(ui.inset,14,false));
        modes.setPadding(dp,0,dp/2,0);
        modes.setPopupBackgroundDrawable(ui.rounded(ui.surface,16,true));
        modes.setEnabled(previous==null);
        android.content.SharedPreferences backendPrefs=app.getSharedPreferences("javis_side_backend",Activity.MODE_PRIVATE);
        int selectedBackend=previous!=null?(StandardDisplay.active()?1:0):
            SideBackend.selection(SideBackend.fromPreference(backendPrefs.getString("preferred_backend",null)));
        modes.setSelection(selectedBackend);
        modeRow.addView(modes,new LinearLayout.LayoutParams(0,ui.dp(44),1.5f));
        modes.setOnItemSelectedListener(new android.widget.AdapterView.OnItemSelectedListener(){
            public void onItemSelected(android.widget.AdapterView<?> parent,View item,int position,long id){
                if(previous==null&&position>=0&&position<3){
                    int backend=position==1?SideBackend.STANDARD:position==2?SideBackend.SHIZUKU:SideBackend.ROOT;
                    backendPrefs.edit().putString("preferred_backend",SideBackend.toPreference(backend)).apply();
                }
            }
            public void onNothingSelected(android.widget.AdapterView<?> parent){}
        });
        view.addView(modeRow,-1,-2);
        TextView empty=ui.label("",14,false);
        empty.setPadding(dp,dp,dp,dp);
        empty.setText("Đang tải danh sách ứng dụng…");
        view.addView(empty,-1,-2);
        ListView list=new ListView(ui.context());
        list.setEmptyView(empty);
        list.setDivider(new android.graphics.drawable.ColorDrawable(ui.line));list.setDividerHeight(1);
        view.addView(list,-1,Math.min(dp*21,activity.getResources().getDisplayMetrics().heightPixels*38/100));
        AlertDialog dialog=SideUi.builder(activity).setTitle("Mở trên màn hình ảo")
                .setView(view).setNegativeButton("Hủy",null)
                .setNeutralButton("Kiểm tra bằng Javis", previous!=null ? null : (d,w)->{
                    Item check=new Item(new ComponentName(activity,StandardDisplayTestActivity.class),"Kiểm tra bằng Javis");
                    if(modes.getSelectedItemPosition()==2) { ShizukuDisplayPanel.show(activity,host,check.component,check.name); return; }
                    standard=true; launch(check,false);
                }).show();
        ui.style(dialog);
        if (previous!=null) dialog.getButton(AlertDialog.BUTTON_NEUTRAL).setEnabled(false);
        new Thread(()->{
            ArrayList<Item> all;
            try { all=entries(); }
            catch(RuntimeException failed) {
                main.post(()->empty.setText("Không đọc được danh sách ứng dụng.")); return;
            }
            main.post(()->{
                if (!dialog.isShowing() || !current(activity,chat)) return;
                ArrayList<Item> matches=new ArrayList<>(all);
                BaseAdapter adapter=new BaseAdapter(){
                    public int getCount(){return matches.size();}
                    public Item getItem(int i){return matches.get(i);}
                    public long getItemId(int i){return i;}
                    public View getView(int i,View recycled,ViewGroup parent){
                        LinearLayout rowBox;
                        TextView title,desc;
                        if(recycled instanceof LinearLayout && ((LinearLayout)recycled).getChildCount()==2){
                            rowBox=(LinearLayout)recycled;
                            LinearLayout labels=(LinearLayout)rowBox.getChildAt(0);
                            title=(TextView)labels.getChildAt(0);desc=(TextView)labels.getChildAt(1);
                        }else{
                            rowBox=new LinearLayout(ui.context());
                            rowBox.setGravity(android.view.Gravity.CENTER_VERTICAL);
                            rowBox.setPadding(dp,ui.dp(10),dp,ui.dp(10));
                            android.graphics.drawable.RippleDrawable ripple=new android.graphics.drawable.RippleDrawable(
                                    android.content.res.ColorStateList.valueOf(ui.dark?0x22ffffff:0x16000000),ui.rounded(ui.surface,14,false),null);
                            rowBox.setBackground(ripple);
                            LinearLayout labels=new LinearLayout(ui.context());labels.setOrientation(LinearLayout.VERTICAL);
                            title=ui.label("",16,true);desc=ui.label("",12,false);
                            title.setSingleLine(true);desc.setSingleLine(true);
                            labels.addView(title);labels.addView(desc);
                            rowBox.addView(labels,new LinearLayout.LayoutParams(0,-2,1));
                            TextView arrow=ui.label("›",26,true);arrow.setGravity(android.view.Gravity.CENTER);
                            rowBox.addView(arrow,new LinearLayout.LayoutParams(ui.dp(28),ui.dp(40)));
                        }
                        title.setText(getItem(i).name);
                        desc.setText(getItem(i).component.getPackageName());
                        return rowBox;
                    }
                };
                empty.setText(all.isEmpty()?"Không tìm thấy ứng dụng trên máy.":"Không có kết quả.");
                list.setAdapter(adapter);
                list.setOnItemClickListener((p,v,i,id)->{ Item selected=matches.get(i);standard=modes.getSelectedItemPosition()==1; dialog.dismiss();
                    if(modes.getSelectedItemPosition()==2){ ShizukuDisplayPanel.show(activity,host,selected.component,selected.name); return; }
                    launch(selected); });
                search.setEnabled(true);
                search.addTextChangedListener(new TextWatcher(){
                    public void beforeTextChanged(CharSequence s,int a,int count,int after){}
                    public void onTextChanged(CharSequence s,int a,int b,int c){}
                    public void afterTextChanged(Editable s) {
                        String q=key(s.toString());
                        matches.clear();
                        for (Item item:all) if (q.isEmpty() || item.search.contains(q)) matches.add(item);
                        adapter.notifyDataSetChanged();
                        list.setSelection(0);
                    }
                });
            });
        },"side-apps").start();
    }

    private void launch(Item item) { launch(item,false); }
    private void launch(Item item,boolean requestRoot) {
        if (started || !current(activity,chat) || host.running() || !reserve(chat,previous)) {
            toast("Phiên đã thay đổi. Hãy mở lại từ thanh bên.");return;
        }
        if (requestRoot) standard=false;
        if (previous!=null) standard=StandardDisplay.active();
        if (!standard && previous==null) StandardDisplay.exitExperiment();
        if (standard && host.inputService()==null) { completeOpening(); toast("Bật Trợ năng cho Javis trước khi thử không root."); return; }
        started=true;
        aborted=false;
        DisplayProbe probe=new DisplayProbe(host,app,requestRoot,standard);
        try {
            String message=standard?"Đang thử API Android không root…":requestRoot?"Đang chờ trình quản lý root…":"Đang mở màn hình ảo…";
            progress=SideUi.builder(activity).setMessage(message).setCancelable(false)
                .setNegativeButton("Hủy",(d,w)->{ aborted=true;probe.cancel(); }).show();
        } catch(RuntimeException unavailable) { finish();return; }
        if (previous!=null) { ready(item,previous);return; }
        new Thread(()->{
            probe.run();
            main.post(()->{
                if (probe.cancelled()) { fail(probe.token,"Đã hủy mở màn hình ảo.");return; }
                if (probe.token!=null) { ready(item,probe.token);return; }
                finish();
                if (!current(activity,chat)) return;
                AlertDialog.Builder box=SideUi.builder(activity)
                    .setTitle("Chưa mở được màn hình ảo").setMessage(probe.report())
                    .setNegativeButton("Đóng",null)
                    .setPositiveButton("Thử lại",(d,w)->launch(item,false));
                if (standard) box.setNeutralButton("Thử đường gốc",(d,w)->{standard=false;launch(item,false);});
                else if (probe.canAsk()) box.setNeutralButton("Yêu cầu root",(d,w)->launch(item,true));
                box.show();
            });
        },"side-display").start();
    }
    private void finish() {
        started=false;
        completeOpening();
        if (!activity.isDestroyed() && progress!=null && progress.isShowing()) progress.dismiss();
    }
    private void fail(Object token,String message) {
        if (previous==null && token!=null) {
            if (!closeIdle(token)) {
                // An unclaimed display may have been created while the activity was destroyed.
                synchronized(host.lock()) {
                    if (host.token()==token && !owns(chat,token)) {
                        new Thread(()->{
                            try { host.close(app,token); }
                            catch(RuntimeException ignored) { toast("Chưa giải phóng được màn hình vừa tạo."); }
                        },"side-abort").start();
                    }
                }
            }
        }
        finish();
        toast(message);
    }
    private void ready(Item item,Object token) {
        if (token==null) {
            fail(null,"Phiên đã kết thúc. Mở lại từ thanh bên.");return;
        }
        if (!current(activity,chat) || host.running()) {
            fail(token,"Cuộc trò chuyện đã thay đổi hoặc Agent đang bận.");return;
        }
        int id=attachSide(chat,token,previous==null);
        if (id<=0) { fail(token,"Không thể gắn màn hình vào phiên hiện tại.");return; }
        try {
            host.modeChanged(true);
            host.manual(true);
            Intent service=new Intent().setClassName(activity,"io.github.mangi.eta.agent.runtime.AgentRuntimeService")
                    .setAction(activity.getPackageName()+".SIDE_STAGE");
            if (activity.startService(service)==null) throw new IllegalStateException();
            reveal(item,token,id,0);
        } catch(RuntimeException unavailable) { fail(token,"Không khởi động được dịch vụ màn hình ảo."); }
    }
    private void reveal(Item item,Object token,int id,int attempt) {
        if (aborted || !current(activity,chat) || host.running() || !owns(chat,token) || !host.enabled()) {
            fail(token,"Phiên hiển thị đã thay đổi.");return;
        }
        try {
            if (!host.revealSide(id)) {
                if (attempt>=24) {fail(token,"Không hiện được cửa sổ. Kiểm tra Trợ năng hoặc quyền cửa sổ nổi.");return;}
                main.postDelayed(()->reveal(item,token,id,attempt+1),80);
                return;
            }
            if (item!=null) {
                DisplayManager dm=activity.getSystemService(DisplayManager.class);
                if (id<=0 || dm==null || dm.getDisplay(id)==null) throw new IllegalStateException();
                Intent intent=Intent.makeMainActivity(item.component).addFlags(
                        Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED);
                if (standard) {
                    intent=Intent.makeMainActivity(item.component).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_MULTIPLE_TASK);
                    if (!StandardDisplay.allowLaunch(activity,id,intent)) { fail(token,"APP_LAUNCH_DENIED: Đã tạo màn hình phụ, Android không cho mở ứng dụng này."); return; }
                    StandardDisplay.expect(id,item.component.getPackageName());
                }
                // This intent is never retried with display 0.
                activity.startActivity(intent,ActivityOptions.makeBasic().setLaunchDisplayId(id).toBundle());
                if (standard) { confirmStandard(item,token,id,0); return; }
                host.caption(id,item.name,item.component.getPackageName());
            }
            finish();
            toast("Đã ghim màn hình ảo cho chat này.");
        } catch(RuntimeException refused) {
            fail(token,standard?"APP_LAUNCH_FAILED: Android từ chối mở trên màn hình phụ.":"Không mở được ứng dụng trên màn hình ảo. Hãy thử ứng dụng khác.");
        }
    }
    private void confirmStandard(Item item,Object token,int id,int attempt) {
        if (aborted || !current(activity,chat) || host.running() || !owns(chat,token)) { fail(token,"Phiên đã thay đổi."); return; }
        if (StandardDisplay.verified(id,host.inputService())) {
            host.caption(id,item.name+" · Không root",item.component.getPackageName());
            finish(); toast("Đã xác nhận ứng dụng trên màn hình phụ. Chạm thử; không nhập dữ liệu nhạy cảm."); return;
        }
        if (attempt>=25) { fail(token,"TARGET_NOT_OBSERVED: Màn hình đã tạo, không xác nhận ứng dụng trên màn hình phụ qua Trợ năng. Đã dừng."); return; }
        main.postDelayed(()->confirmStandard(item,token,id,attempt+1),200);
    }
}
