import com.webslinger.physics.SwingPhysics;
public class SwingSim {
  static void run(String name,double px,double py,double pz,double vx,double vy,double vz,double ax,double ay,double az,boolean pump){
    SwingPhysics.Out o=new SwingPhysics.Out();
    double len=Math.sqrt((px-ax)*(px-ax)+(py-ay)*(py-ay)+(pz-az)*(pz-az));
    double maxSp=0,minX=1e9,maxX=-1e9,minY=1e9,stretch=0;
    for(int t=0;t<300;t++){
      px+=vx;py+=vy;pz+=vz; vy=(vy-0.08)*0.98; vx*=0.91; vz*=0.91;
      double wx = pump ? (vx>0?1:-1) : 0;
      SwingPhysics.step(px,py,pz,vx,vy,vz,ax,ay,az,len,wx,0,false,false,o);
      px+=o.cx;py+=o.cy;pz+=o.cz;vx=o.vx;vy=o.vy;vz=o.vz;len=o.len;
      double d=Math.sqrt((px-ax)*(px-ax)+(py-ay)*(py-ay)+(pz-az)*(pz-az)); stretch=Math.max(stretch,d-len);
      maxSp=Math.max(maxSp,Math.sqrt(vx*vx+vy*vy+vz*vz)); minX=Math.min(minX,px);maxX=Math.max(maxX,px);minY=Math.min(minY,py);
    }
    System.out.printf("%-34s maxSpeed=%.2f b/t (%.0f b/s)  x:[%.1f,%.1f]  lowestY=%.1f  stretch=%.3f finalLen=%.1f%n",name,maxSp,maxSp*20,minX,maxX,minY,stretch,len);
  }
  public static void main(String[] a){
    run("small swing, no pumping",-10,24,0,0.5,0.2,0,0,40,0,false);
    run("jump-off from rooftop, 20 up",-6,30,0,0.45,0.3,0,0,50,0,false);
    run("same with pumping (W held)",-6,30,0,0.45,0.3,0,0,50,0,true);
    run("steep: anchor 35 up, start low",-4,10,0,0.3,0.1,0,0,45,0,true);
  }
}
