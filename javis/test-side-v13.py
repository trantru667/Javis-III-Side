"""Guard the primary/virtual prompt separation, explicit handoff and compact controls."""
from pathlib import Path
src=Path(__file__).resolve().parent.parent/'app/src/main/java/vn/javis/iii'
panel=(src/'ShizukuDisplayPanel.java').read_text()
prompt=(src/'HyperOsLaunchPrompt.java').read_text()
ui=(src/'SideUi.java').read_text()
launch=panel[panel.index('private void launch('):panel.index('private void clearObservation(')]
assert launch.index('isActivityStartAllowedOnDisplay(owner,id,intent)')<launch.index('detachUi()')<launch.index('caller.startActivity(intent,ActivityOptions.makeBasic().setLaunchDisplayId(id)')
assert 'if(!component.getPackageName().equals(app.getPackageName()))' in launch
assert 'caller.getDisplay().getDisplayId()==Display.DEFAULT_DISPLAY' in launch
assert 'SystemClock.uptimeMillis()+30000L' in launch
observe=panel[panel.index('private void observeLaunch()'):panel.index('private boolean targetVisible()')]
assert 'observe(app,svc,Display.DEFAULT_DISPLAY,name)' in observe and 'observe(app,svc,id,name)' in observe
assert 'SystemClock.uptimeMillis()>=observeUntil' in observe
assert 'seenMain=lastMain' in observe and 'seenSecondary=lastSecondary' in observe
assert 'onActivityStopped' in panel and 'a==launchOwner.get())observeUntil=0' in panel
read=prompt[prompt.index('static Observation observe('):prompt.index('static HyperOsLaunchPrompt find(')]
assert 'getWindowsOnAllDisplays().get(display)' in read
assert read.index('if(!system(ctx,pkg))continue')<read.index('scan(root,scan,0,0,0)')
assert 'LaunchPromptPolicy.launchQuestion' in read and 'scan.labelMask' in read
assert 'scan.text.toString()' in read
assert 'new Observation(display,ws.size(),sys,window,matched)' in read
assert 'return new Observation(display,-1,0,-1,null)' in read
assert 'verified=visible&&mapped&&!primaryPrompt&&p==null&&targetVisible()' in panel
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
