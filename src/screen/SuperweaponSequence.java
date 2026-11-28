package screen;

import entity.Superweapon;
import entity.SuperweaponFight;
import java.awt.AlphaComposite;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/** Story Level 40 transformation and destruction, also usable by the sandbox. */
public final class SuperweaponSequence {
    public enum Phase { INTRO, WAITING, ASSEMBLY, FIGHT, OUTRO, FINISHED }
    public static final int DISASSEMBLY_LENGTH=64, ASSEMBLY_LENGTH=136;
    private static final int OUTRO_LENGTH=230;
    private static final int[] PORT_X={7,36,63,87,136,160,187,217};
    private static final int[] PORT_Y={49,62,73,82,82,73,62,49};
    private static final Color RED=new Color(0xff2838), WHITE=new Color(0xffd6d6);
    private final int width,height,commanderX,commanderY;
    private final SuperweaponFight fight;
    private final List<Tile> source=new ArrayList<>(), hull=new ArrayList<>();
    private final List<Burst> bursts=new ArrayList<>();
    private final BufferedImage commander;
    private Phase phase=Phase.INTRO;
    private int frame,phaseStart;
    private boolean confirmationArmed;

    public SuperweaponSequence(int width,int height,boolean invincible,long seed){
        this(width,height,invincible,seed,3,(width-26)/2,(width-144)/2,84);
    }
    /** The wreck starts at the actual Commander's last on-screen coordinates. */
    public SuperweaponSequence(int width,int height,boolean invincible,long seed,int lives,int playerX,int commanderX,int commanderY){
        this.width=width;this.height=height;this.commanderX=commanderX;this.commanderY=commanderY;
        fight=new SuperweaponFight(width,height,invincible,seed^0x51A7E0D2L);
        fight.initializeStoryPlayer(lives,playerX);
        commander=commanderImage();
        Random r=new Random(seed);
        split(commander,commanderX,commanderY,8,source,r);
        int h=Math.round(width*Superweapon.ART_HEIGHT/(float)Superweapon.ART_WIDTH);
        BufferedImage img=new BufferedImage(width,h,BufferedImage.TYPE_INT_ARGB);
        Graphics2D g=img.createGraphics();Superweapon.draw(g,width,0);g.dispose();
        split(img,0,Superweapon.TOP_Y,12,hull,r);
        for(int i=0;i<44;i++){
            Tile t=hull.get(r.nextInt(hull.size()));
            bursts.add(new Burst(t.x+6,t.y+6,6+i*2+r.nextInt(20),16+r.nextInt(22),10+r.nextInt(23)));
        }
    }
    private void split(BufferedImage image,int ox,int oy,int size,List<Tile> result,Random r){
        for(int y=0;y<image.getHeight();y+=size)for(int x=0;x<image.getWidth();x+=size){
            int w=Math.min(size,image.getWidth()-x),h=Math.min(size,image.getHeight()-y);boolean visible=false;
            for(int yy=0;yy<h&&!visible;yy++)for(int xx=0;xx<w;xx++)if((image.getRGB(x+xx,y+yy)>>>24)!=0){visible=true;break;}
            if(!visible)continue;
            BufferedImage piece=image.getSubimage(x,y,w,h);
            result.add(new Tile(piece,ox+x,oy+y,r.nextInt(38),r.nextDouble()*2-1,r.nextDouble()*2,r.nextDouble()*2-1));
        }
    }
    public Phase getPhase(){return phase;}
    public SuperweaponFight getFight(){return fight;}
    public boolean isFinished(){return phase==Phase.FINISHED;}
    public boolean isFightActive(){return phase==Phase.FIGHT;}
    public int getFrame(){return frame;}
    public int getPhaseFrame(){return frame-phaseStart;}
    private void enter(Phase p){phase=p;phaseStart=frame;}
    /** Debug/test shortcut; normal players must confirm the waiting frame. */
    public void skipIntro(){if(phase==Phase.INTRO||phase==Phase.WAITING||phase==Phase.ASSEMBLY)enter(Phase.FIGHT);}
    public void skipOutro(){if(phase==Phase.OUTRO)enter(Phase.FINISHED);}
    public boolean isWaitingForConfirmation(){return phase==Phase.WAITING;}
    /** Call while the regular pause menu is open to require a fresh press afterward. */
    public void requireConfirmationRelease(){confirmationArmed=false;}
    public void tick(int direction,boolean fire){tick(direction,fire,false);}
    /** Confirm is the combined Space / Enter / mouse state. Held shooting cannot skip the wait. */
    public void tick(int direction,boolean fire,boolean confirm){
        if(phase==Phase.WAITING){
            if(!confirm)confirmationArmed=true;
            else if(confirmationArmed){confirmationArmed=false;enter(Phase.ASSEMBLY);}
            return; // no cinematic or combat clock advances while awaiting input
        }
        frame++;
        switch(phase){
            case INTRO: if(getPhaseFrame()>=DISASSEMBLY_LENGTH){confirmationArmed=false;enter(Phase.WAITING);}break;
            case ASSEMBLY: if(getPhaseFrame()>=ASSEMBLY_LENGTH)enter(Phase.FIGHT);break;
            case FIGHT: fight.tick(direction,fire);if(fight.isWon())enter(Phase.OUTRO);break;
            case OUTRO: if(getPhaseFrame()>=OUTRO_LENGTH)enter(Phase.FINISHED);break;
            case FINISHED: break;
            case WAITING: break;
        }
    }
    public void draw(Graphics2D g,Font font){
        drawWorld(g);
        if(phase==Phase.FIGHT)fight.drawHud(g,font);
        else if(phase==Phase.INTRO||phase==Phase.WAITING||phase==Phase.ASSEMBLY)banner(g,font,getCinematicLabel());
        else if(phase==Phase.OUTRO||phase==Phase.FINISHED)banner(g,font,"SUPERWEAPON DESTROYED");
    }
    /** Native GameScreen draws the existing HUD separately. */
    public void drawWorld(Graphics2D target){
        Graphics2D g=(Graphics2D)target.create();
        try{
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION,RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_OFF);
            g.clipRect(0,84,width,Math.max(0,height-84));
            switch(phase){
                case INTRO: drawDisassembly(g,getPhaseFrame());break;
                case WAITING: drawDisassembly(g,DISASSEMBLY_LENGTH);break;
                case ASSEMBLY: drawAssembly(g,getPhaseFrame());break;
                case FIGHT: fight.draw(g);break;
                case OUTRO: drawOutro(g);break;
                case FINISHED: break;
            }
        }finally{g.dispose();}
    }
    public String getCinematicLabel(){
        return switch(phase){
            case INTRO -> "";
            case WAITING -> "SPACE / ENTER / CLICK TO CONTINUE";
            case ASSEMBLY -> "";
            case OUTRO,FINISHED -> "SUPERWEAPON DESTROYED";
            default -> "";
        };
    }
    private double scatteredX(Tile p){
        double cx=commanderX+72.0;
        return Math.max(4,Math.min(width-p.image.getWidth()-4,cx+(p.x-cx)*1.65+p.drift*19));
    }
    private double scatteredY(Tile p){
        double cy=commanderY+40.0;
        return Math.max(90,Math.min(height-85,cy+(p.y-cy)*1.5-12+(p.fall-1)*18));
    }
    private void drawDisassembly(Graphics2D g,int t){
        if(t<18){
            g.drawImage(commander,commanderX,commanderY,null);
            if(t%12<5){g.setColor(new Color(255,214,214,120));g.fillRect(commanderX+70,commanderY+20,4,40);}
            return;
        }
        for(Tile p:source){
            double u=clamp((t-18-p.delay*.20)/38.0);
            double e=1-Math.pow(1-u,3);
            double x=p.x+(scatteredX(p)-p.x)*e;
            double y=p.y+(scatteredY(p)-p.y)*e;
            piece(g,p,x,y,e*p.spin*.65,1f);
            if(u>.1&&u<.95)trail(g,x,y+7,u,p.drift,false);
        }
    }
    private void drawAssembly(Graphics2D g,int t){
        for(Tile p:source){
            double u=clamp((t-p.delay*.45)/62.0);
            if(u>=1)continue;
            double sx=scatteredX(p),sy=scatteredY(p);
            double x=sx+(width/2.0-sx)*u*.45+p.drift*90*Math.sin(u*Math.PI);
            double y=sy-(sy+30)*u;
            piece(g,p,x,y,p.spin*(.65+u*2),(float)(1-u*.3));
            if(u>.1&&u<.95)trail(g,x,y+7,u,p.drift,false);
        }
        // Assemble the hull only after the player confirms and the wreck rises.
        for(Tile p:hull){
            double u=clamp((t-28-p.delay)/66.0);
            if(u<=0)continue;
            double e=1-Math.pow(1-u,3);
            double x=width/2.0+(p.x-width/2.0)*e+p.drift*25*Math.sin(u*Math.PI);
            double y=p.y-(1-e)*(p.y-52);
            piece(g,p,x,y,0,(float)Math.min(1,.25+u));
        }
        if(t>=131){
            animated(g,t,false);
            Superweapon.drawOverlay(g,width,Superweapon.TOP_Y,false,(136-t)/20f);
        }
        if(t>=18&&t<=110){
            int x=width/2,y=94;
            int r=3+(t/3)%12;g.setColor(RED);g.fillRect(x-r,y,2*r,2);g.fillRect(x,y-r,2,2*r);
            g.setColor(WHITE);g.fillRect(x-2,y-2,4,4);
        }
    }
    private void animated(Graphics2D g,int t,boolean overdrive){
        Superweapon.drawAnimated(g,width,Superweapon.TOP_Y,t,overdrive,PORT_X,PORT_Y,new float[8],new float[8],0,0,0);
    }
    private void drawOutro(Graphics2D g){
        int t=getPhaseFrame();
        if(t<16){animated(g,t,true);if(t%8<4)Superweapon.drawOverlay(g,width,Superweapon.TOP_Y,false,.55f);}
        else for(Tile p:hull){
            double a=t-16-p.delay*1.6;
            if(a<0){piece(g,p,p.x,p.y,0,1);continue;}
            double x=p.x+p.drift*a*1.5,y=p.y+(p.fall-.7)*a+.025*a*a;
            if(y>height+30)continue;
            trail(g,x,y,a,p.drift,true);
            piece(g,p,x,y,a*p.spin*.035,(float)clamp((height+30-y)/35));
            if(a<55){g.setColor(new Color(255,84,48,190));g.fillRect((int)x+3,(int)y,4,3);}
        }
        for(Burst b:bursts){
            double u=(t-b.start)/(double)b.life;if(u<0||u>=1)continue;
            int r=(int)(b.radius*(.3+u)),a=(int)(255*(1-u));
            g.setColor(new Color(255,40,56,a/3));g.fillOval(b.x-r,b.y-r,2*r,2*r);
            g.setColor(new Color(255,110,65,a));g.fillRect(b.x-r/2,b.y-2,r,4);g.fillRect(b.x-2,b.y-r/2,4,r);
            g.setColor(new Color(255,214,214,a));g.fillRect(b.x-3,b.y-3,6,6);
            for(int i=0;i<8;i++){double angle=i*Math.PI/4;int x=b.x+(int)(Math.cos(angle)*r),y=b.y+(int)(Math.sin(angle)*r);g.fillRect(x,y,2,2);}
        }
    }
    private void piece(Graphics2D g,Tile p,double x,double y,double angle,float alpha){
        Graphics2D q=(Graphics2D)g.create();
        try{q.setComposite(AlphaComposite.SrcOver.derive(Math.max(0,Math.min(1,alpha))));q.translate(Math.round(x),Math.round(y));q.rotate(angle,p.image.getWidth()/2.0,p.image.getHeight()/2.0);q.drawImage(p.image,0,0,null);}finally{q.dispose();}
    }
    private void trail(Graphics2D g,double x,double y,double age,double drift,boolean burning){
        for(int i=1;i<=5;i++){
            int a=125-i*20;g.setColor(burning?new Color(255,65+i*12,45,a):new Color(255,40,56,a));
            g.fillRect((int)(x-drift*i*2),(int)(y+(burning?-i*5:i*5)),2,3);
        }
    }
    private void banner(Graphics2D g,Font font,String label){g.setFont(font);g.setColor(phase==Phase.WAITING?Color.WHITE:WHITE);g.drawString(label,(width-g.getFontMetrics().stringWidth(label))/2,34);}
    private static double clamp(double x){return Math.max(0,Math.min(1,x));}
    private record Tile(BufferedImage image,int x,int y,int delay,double drift,double fall,double spin){}
    private record Burst(int x,int y,int start,int life,int radius){}

    // The original AICommander FORM_2 sprite, copied from the current branch.
    private static BufferedImage commanderImage(){
        String[] art={
                "...................................rr...................................",
                "...................................rr...................................",
                "................................rrrrrrrr................................",
                "...........................r..rrr.dlld.rrrrrr...........................",
                ".........................rr.......dlld......rrr.........................",
                ".......................rrr........dlld.......rrrr.......................",
                "......................or.rr.......dlld......rrr.ro......................",
                "......................dl...rrrr...dlldrrrrrrr...ld......................",
                "................o.....dl.........rdlldr.........ld.....o................",
                "...........r......r...dl..........kllk..........ld...r......r...........",
                "..........or..........dl.....r...kloolk...r.....ld..........ro..........",
                "....o.....dl..........dl....r...klloollk...r....ld..........ld.....o....",
                "......r...dl..kkkkkkkkllkkkkr..kllgoogllk..rkkkkllkkkkkkkk..ld...r......",
                "..........dlrkglrllllllllllk..kllrrkkrrllk..kllllllllllrlgkrld..........",
                ".........klggggggrgggggggggk.kllrrokkorrllk.kgggggggggrgggggglk.........",
                ".......rkgggggggrrrrrgrrgrrgkllrrwwkkrorrllkgrrgrrgrrrrrgggggggkr.......",
                ".....kkggrrrrrggggrgggggggggllgrorrkkrrorgllgggggggggrggggrrrrrggkk.....",
                "......rgggggrggggggrgggggggllgrrorrkkrrorrgllgggggggrggggggrgggggr......",
                ".......kgooorggdddddddddddloooroorrkkrrooroooldddddddddddggrooogk.......",
                ".....rkggggggggggogggogggogllgrrorrkkrrorrgllgogggogggoggggggggggkr.....",
                "......kggrrrrggggggggggrggggllgrorrkkrrorgllggggrggggggggggrrrrggk......",
                ".......rggggggggggggggggrggggllrrorkkrorrllggggrggggggggggggggggr.......",
                "......kkkggggggkkgggggggggggggllrrokkorrllgggggggggggggkkggggggkkk......",
                ".........rgkggk..kkddddddddddddrlrrkkrrlrddddddddddddkk..kggkgr.........",
                "..........r.kkk....kkdddddddddr.klgddglk.rdddddddddkk....kkk.r..........",
                "..........r..........kkdkdkdddk..klgglk..kdddkdkdkk..........r..........",
                "..........r......r.r.r.r.r.kgggkkgorrogkkgggk.r.r.r.r.r......r..........",
                "..........o......r.r.r.r.r..kgggggorrogggggk..r.r.r.r.r......o..........",
                ".................r.r.r.r.r..kgggggorrogggggk..r.r.r.r.r.................",
                ".................r.o.r.o.r..kgggggorrogggggk..r.o.r.o.r.................",
                ".................r...r...r..kggggoorrooggggk..r...r...r.................",
                ".................o...r...o...kgggoorroogggk...o...r...o.................",
                ".....................o.......kgggoorroogggk.......o.....................",
                "............................kgggooorrooogggk............................",
                ".............................kggooorroooggk.............................",
                "..............................kgooorrooogk..............................",
                "..............................kkooorroookk..............................",
                ".............................kk..........kk.............................",
                "..............................k..........k..............................",
                "..............................k..........k.............................."};
        BufferedImage im=new BufferedImage(144,80,BufferedImage.TYPE_INT_ARGB);Graphics2D g=im.createGraphics();
        try{for(int y=0;y<art.length;y++)for(int x=0;x<art[y].length();x++){
            int rgb=switch(art[y].charAt(x)){case 'k'->0x120a10;case 'd'->0x322834;case 'g'->0x544c5a;case 'l'->0x8c8494;case 'r'->0xff2838;case 'o'->0x960e1e;case 'w'->0xffd6d6;default->-1;};
            if(rgb!=-1){g.setColor(new Color(rgb));g.fillRect(x*2,y*2,2,2);}
        }}finally{g.dispose();}return im;
    }
}
