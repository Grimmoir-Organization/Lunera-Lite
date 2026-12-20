package org.grimmoir.luneralite;
final class LyricLinesTest {
    public static void main(String[] args){
        LyricLines l=new LyricLines("[ar:Test]\n[00:10.50][01:01.200]Again\n[00:01.2]Start");
        assert l.text.equals("Start\nAgain\nAgain\n");
        assert l.lineAt(1199)==-1 && l.lineAt(1200)==0;
        assert l.lineAt(10499)==0 && l.lineAt(10500)==6;
        assert l.lineAt(61200)==12 && l.lineAt(0)==-1;
        LyricLines plain=new LyricLines("plain text");
        assert plain.lineAt(12000)==-1 && plain.text.equals("plain text");
        System.out.println("Lyrics checks passed");
    }
}
