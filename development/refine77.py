from pathlib import Path
p=Path(__file__).resolve().parents[1]/'app/src/main/java/com/pratik/imagetap'
f=p/'AutoTapUi.java';s=f.read_text();a=s.index(' static void count(');b=s.index('\n static void settings',a);s=s[:a]+''' static void count(Context c,AutoTapPlan original,Consumer<AutoTapPlan> saved){
  LinearLayout box=form(c);add(box,Ui.label(c,"How many tap points?",18,Ui.CREAM));
  LinearLayout stepper=new LinearLayout(c);stepper.setGravity(Gravity.CENTER_VERTICAL);add(box,stepper);
  Button minus=Ui.button(c,"−",false),plus=Ui.button(c,"+",false);minus.setContentDescription("Remove one tap point");plus.setContentDescription("Add one tap point");
  EditText count=new EditText(new android.view.ContextThemeWrapper(c,R.style.DialogTheme));count.setContentDescription("Number of tap targets");count.setInputType(android.text.InputType.TYPE_CLASS_NUMBER);count.setSingleLine(true);count.setTextColor(Ui.CREAM);count.setTextSize(28);count.setGravity(Gravity.CENTER);count.setText(Integer.toString(original.points.size()));count.setSelectAllOnFocus(true);
  stepper.addView(minus,new LinearLayout.LayoutParams(Ui.dp(c,56),Ui.dp(c,56)));stepper.addView(count,new LinearLayout.LayoutParams(0,Ui.dp(c,64),1));stepper.addView(plus,new LinearLayout.LayoutParams(Ui.dp(c,56),Ui.dp(c,56)));
  java.util.function.IntConsumer adjust=delta->{try{int n=Integer.parseInt(count.getText().toString());count.setText(Integer.toString(Math.max(1,Math.min(AutoTapPlan.MAX_TARGETS,n+delta))));}catch(NumberFormatException e){count.setText("1");}};minus.setOnClickListener(v->adjust.accept(-1));plus.setOnClickListener(v->adjust.accept(1));
  add(box,Ui.label(c,"1–"+AutoTapPlan.MAX_TARGETS+" points. You can also type a number. Applying starts a new run; reducing the count removes the last points.",13,Ui.MUTED));
  dialog(c,"Number of targets",box,"Apply",()->{int n;try{n=Integer.parseInt(count.getText().toString());}catch(NumberFormatException e){throw new IllegalArgumentException("Enter a whole number");}if(n<1||n>AutoTapPlan.MAX_TARGETS)throw new IllegalArgumentException("Choose 1–"+AutoTapPlan.MAX_TARGETS+" points");AutoTapPlan p=AutoTapPlan.decode(original.encode());p.count(n);saved.accept(p);});
 }
''' +s[b:];f.write_text(s)
f=p.parents[3]/'test/java/com/pratik/imagetap/AutoTapUi73Test.java'
# Resolve from project rather than Android package parents.
f=Path(__file__).resolve().parents[1]/'app/src/test/java/com/pratik/imagetap/AutoTapUi73Test.java';s=f.read_text().replace('NumberPicker n=findType(d.findViewById(android.R.id.content),NumberPicker.class);assertNotNull(n);n.setValue(2);','EditText n=findType(d.findViewById(android.R.id.content),EditText.class);assertNotNull(n);n.setText("2");');f.write_text(s)
f=p/'AutomationUi.java';s=f.read_text();
if 'TextView eyebrow=' in s:
 a=s.index('TextView eyebrow=');b=s.index('TextView heading=',a);s=s[:a]+s[b:]
s=s.replace('Run a sequence without image detection. Each wait begins after the previous step completes. Edits apply on restart.','Each wait begins after the previous action finishes.');f.write_text(s)
f=p/'MainActivity.java';s=f.read_text().replace('private String valueLabel(String key,int value,String suffix){','private String valueLabel(String key,int value,String suffix){if(key.equals("scanWorkers"))return value==0?"Auto":Integer.toString(value);');s=s.replace('toggle("Live focus guides",','button("Reset popup sizes to 100%",()->{prefs.edit().putInt("simplePopupSize",100).putInt("advancedPopupSize",100).apply();if(TapService.instance!=null)TapService.instance.applyLauncherPreference();render();});toggle("Live focus guides",');f.write_text(s)
