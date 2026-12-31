"""Guard the primary/virtual prompt separation, explicit handoff and compact controls."""
from pathlib import Path
src=Path(__file__).resolve().parent.parent/'app/src/main/java/vn/javis/iii'
panel=(src/'ShizukuDisplayPanel.java').read_text()
prompt=(src/'HyperOsLaunchPrompt.java').read_text()
ui=(src/'SideUi.java').read_text()
launch=panel[panel.index('private void launch('):panel.index('private void clearObservation(')]
assert 'new Intent(app,ShizukuLaunchActivity.class).putExtra("lease",holdToken)' in launch
assert launch.index('isActivityStartAllowedOnDisplay(owner,id,intent)')<launch.index('owner.startActivity(intent,ActivityOptions.makeBasic().setLaunchDisplayId(id)')
assert 'detachUi()' not in launch and 'caller.getIntent().getLongExtra("lease",0)!=holdToken' in launch
assert launch.index('targetVisible(app.getPackageName())')<launch.index('a.launchUntil=0;')<launch.index('isActivityStartAllowedOnDisplay(caller,id,intent)')<launch.index('caller.startActivity(intent,ActivityOptions.makeBasic().setLaunchDisplayId(id)')
assert 'caller.getDisplay().getDisplayId()!=id' in launch and 'owner.getDisplay().getDisplayId()==Display.DEFAULT_DISPLAY' in launch
assert 'SystemClock.uptimeMillis()+30000L' in launch and 'SystemClock.uptimeMillis()>=a.launchUntil' in launch
assert 'if(a.launchUntil>0)launchTarget(a);' in panel
assert 'if(attempt!=null){refreshWindows();updateEvidence();return;}' in panel
assert 'svc.clearCache()' in launch and 'SHIZUKU_WINDOWS_UNAVAILABLE' in launch
observe=panel[panel.index('private void observeLaunch('):panel.index('private boolean targetVisible()')]
assert 'observe(app,svc,Display.DEFAULT_DISPLAY,name,null)' in observe
assert observe.index('SystemClock.uptimeMillis()<observeUntil')<observe.index('else lastMain=null;')<observe.index('observe(app,svc,id,name,')
assert 'seenMain=lastMain' in observe and 'seenSecondary=lastSecondary' in observe
assert 'onActivityStopped' in panel and 'a==launchOwner.get()){observeUntil=0;lastMain=null;' in panel
read=prompt[prompt.index('static Observation observe('):prompt.index('boolean hits(')]
assert 'getWindowsOnAllDisplays().get(display)' in read
assert read.index('if(!system(ctx,pkg))continue')<read.index('scan(root,scan,')
assert 'LaunchPromptPolicy.launchQuestion' in read and 'hasChoices(scan.labelMask)' in read
assert 'display>0&&profile!=null' in read and 'if(!mapped||!hasChoices(scan.mask))scan.rects.clear()' in read
assert 'new Observation(display,ws.size(),sys,best)' in read
assert all('new Observation(display,'+str(k)+',0,null)' in read for k in [-1,-2,-3])
assert 'verified=mapped&&!primaryPrompt&&!lastSecondary.matched()&&lastSecondary.windows>0&&targetVisible()' in panel
tap=panel[panel.index('private void tap('):panel.index('private void fail(')]
assert 'if(lastMain!=null&&lastMain.matched()' in tap
assert 'setDisplayId(id)' in tap and 'setDisplayId(Display.DEFAULT_DISPLAY)' not in panel
assert panel[panel.index('private void tap('):panel.index('String agentChat()')].count('svc.dispatchGesture(')==1 and 'performAction(' not in prompt+panel
assert 'ui.icon("Ẩn bảng",false)' in panel and 'ui.icon("Đóng phiên",true)' in panel
assert 'hide.setOnClickListener(v->hidePanel())' in panel and 'end.setOnClickListener(v->close())' in panel
assert 'b.setContentDescription(description)' in ui and 'b.setTooltipText(description)' in ui
assert 'ui.dp(44)' in panel and 'ui.button("Ẩn bảng"' not in panel and 'ui.button("Đóng phiên"' not in panel
assert 'setNegativeButton("Xem màn chính",(d,w)->detachUi())' in panel
assert 'stop()' not in panel[panel.index('private void detachUi()'):panel.index('private void setVisible(')]
print('PASS: primary/virtual launch observation, bounded read-only diagnostic, manual handoff and header icon contracts')
