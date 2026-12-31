package probe;
public class ClientCheck implements net.fabricmc.loader.api.entrypoint.PreLaunchEntrypoint {
 public void onPreLaunch(){
 try {
 for(String name:new String[]{"net.minecraft.client.renderer.LevelRenderer","com.github.command17.hammering.Hammering"}){
 Class.forName(name,false,getClass().getClassLoader());
 System.out.println("PASS "+name);
 }
 }catch(Throwable e){e.printStackTrace();System.exit(1);}
 System.exit(0);
 }
}
