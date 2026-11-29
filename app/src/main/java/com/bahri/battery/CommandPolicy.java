package com.bahri.battery;
import java.util.regex.Pattern;
final class CommandPolicy {
 private static final Pattern PACKAGE = Pattern.compile("[A-Za-z][A-Za-z0-9_]*(\\.[A-Za-z][A-Za-z0-9_]*)+");
 static String[] stop(String pkg,int user) {
 if(pkg==null || !PACKAGE.matcher(pkg).matches() || pkg.length()>255 || user<0 || user>999 || pkg.equals("com.bahri.battery") || pkg.equals("moe.shizuku.privileged.api") || pkg.startsWith("com.android.") || pkg.startsWith("com.google.android.gms")) throw new IllegalArgumentException("Protected or invalid package");
 return new String[]{"/system/bin/am","force-stop","--user",Integer.toString(user),pkg};
 }
}