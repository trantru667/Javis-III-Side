"""Add an opt-in ordinary display route; retain the trusted/native route intact."""
from pilot import sm,replace
std='Lvn/javis/iii/StandardDisplay;'
p=sm/'gv7.smali'
# Root bridge is skipped for this one explicit worker, even on a rooted device.
a='move-result v1\n    :try_end_a'
replace(p,a,'move-result v1\n    invoke-static {v1}, '+std+'->allowRoot(Z)Z\n    move-result v1\n    :try_end_a')
# Allow the explicit local route even when the privileged service is absent.
a='if-nez v6, :cond_a\n'
replace(p,a,a+'    invoke-static {}, '+std+'->requested()Z\n    move-result v6\n    if-nez v6, :cond_a\n')
a='.method public static m(Landroid/content/Context;Landroid/view/Surface;III)Landroid/hardware/display/VirtualDisplay;\n    .locals 3'
replace(p,a,a+'\n    invoke-static {}, '+std+'->requested()Z\n    move-result v0\n    if-eqz v0, :javis_trusted_create\n    invoke-static {p0,p1,p2,p3,p4}, '+std+'->create(Landroid/content/Context;Landroid/view/Surface;III)Landroid/hardware/display/VirtualDisplay;\n    move-result-object v0\n    return-object v0\n    :javis_trusted_create')
a='.method public static g(Landroid/hardware/display/DisplayManager;I)Z\n    .locals 4'
replace(p,a,a+'\n    invoke-static {p0,p1}, '+std+'->owns(Landroid/hardware/display/DisplayManager;I)Z\n    move-result v0\n    if-eqz v0, :javis_trusted_validate\n    return v0\n    :javis_trusted_validate')
# The earlier root preparation is unnecessary for the explicit unprivileged route.
p=sm/'vn/javis/iii/EtaHost.smali'
a='invoke-static {p1}, Lbz5;->a(Landroid/content/Context;)V'
replace(p,a,'invoke-static {}, '+std+'->requested()Z\n    move-result v0\n    if-nez v0, :javis_no_root_prepare\n    '+a+'\n    :javis_no_root_prepare')
# Guard GUI requests even if the original executor has lost the active display ID.
p=sm/'jp.smali'
replace(p,'    if-lez v8, :javis_run_tool\n    invoke-static {v0,v7,v8,v13}', '    invoke-static {v0,v7,v8,v13}')
# No legacy touch fallback on the explicitly untrusted display, even if accessibility rejects.
p=sm/'pv7.smali'
replace(p,'    :touch_fallback\n    iget-object v1, v1, Lm37;->k:Ln37;', '    :touch_fallback\n    invoke-static {}, '+std+'->guarded()Z\n    move-result v4\n    if-eqz v4, :javis_trusted_touch\n    sget-object v0,Lop7;->a:Lop7;\n    return-object v0\n    :javis_trusted_touch\n    iget-object v1, v1, Lm37;->k:Ln37;')
# Register the internal benign check activity. Never exported.
from pathlib import Path
p=Path('decoded/AndroidManifest.xml')
replace(p,'</application>','    <activity android:name="vn.javis.iii.StandardDisplayTestActivity" android:exported="false" android:taskAffinity="vn.javis.iii.side.d.selftest" android:theme="@android:style/Theme.Material.Light.NoActionBar" />\n    </application>')

# Isolate the source task of an OEM launch confirmation from the chat on display 0.
replace(p,'</application>','    <activity android:name="vn.javis.iii.ShizukuLaunchActivity" android:exported="false" android:excludeFromRecents="true" android:taskAffinity="vn.javis.iii.side.d.shizuku.launch" android:theme="@android:style/Theme.Material.Light.NoActionBar" />\n    </application>')

# Add the official Shizuku provider protected by the platform permission.
manifest=p.read_text()
assert '</application>' in manifest and 'API_V23' not in manifest
manifest=manifest.replace('</application>', """<provider android:name="vn.javis.iii.JavisShizukuProvider" android:authorities="vn.javis.iii.side.d.shizuku" android:exported="true" android:multiprocess="false" android:permission="android.permission.INTERACT_ACROSS_USERS_FULL" />
        <meta-data android:name="moe.shizuku.client.V3_SUPPORT" android:value="true" />
        <service android:name="vn.javis.iii.ShizukuHoldService" android:exported="false" android:foregroundServiceType="specialUse">
            <property android:name="android.app.PROPERTY_SPECIAL_USE_FGS_SUBTYPE" android:value="User started local secondary display session with visible stop control" />
        </service>
    </application>""", 1)
manifest=manifest.replace('</manifest>', '<uses-permission android:name="moe.shizuku.manager.permission.API_V23" />\n</manifest>',1)
p.write_text(manifest)
