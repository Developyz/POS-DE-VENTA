package pos.database;

import static org.junit.jupiter.api.Assertions.*;
import java.nio.file.*;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class DatabaseProcessLockTest {
    public static final class Probe {
        public static void main(String[] args) throws Exception {
            DatabaseManager.initialize();System.out.println("POS_LOCK_READY");System.out.flush();System.in.read();
        }
    }
    @Test void secondProcessCannotOpenTheSameBusinessDatabase(@TempDir Path temporary) throws Exception {
        Path log=temporary.resolve("first.log"),secondLog=temporary.resolve("second.log");
        String java=Path.of(System.getProperty("java.home"),"bin","java.exe").toString();
        String classpath=System.getProperty("surefire.test.class.path",System.getProperty("java.class.path"));
        var firstBuilder=new ProcessBuilder(java,"-cp",classpath,Probe.class.getName());
        firstBuilder.environment().put("APPDATA",temporary.resolve("data").toString());firstBuilder.redirectErrorStream(true);firstBuilder.redirectOutput(log.toFile());
        Process first=firstBuilder.start();Process second=null;
        try {
            long deadline=System.nanoTime()+TimeUnit.SECONDS.toNanos(25);
            while(System.nanoTime()<deadline && first.isAlive() && !(Files.exists(log)&&read(log).contains("POS_LOCK_READY"))) Thread.sleep(50);
            assertTrue(first.isAlive() && read(log).contains("POS_LOCK_READY"),()->read(log));
            var secondBuilder=new ProcessBuilder(java,"-cp",classpath,Probe.class.getName());
            secondBuilder.environment().put("APPDATA",temporary.resolve("data").toString());secondBuilder.redirectErrorStream(true);secondBuilder.redirectOutput(secondLog.toFile());
            second=secondBuilder.start();assertTrue(second.waitFor(20,TimeUnit.SECONDS),"The second instance must fail promptly");assertNotEquals(0,second.exitValue());
            assertTrue(read(secondLog).contains("El sistema ya"),()->read(secondLog));
            assertTrue(first.isAlive(),"The existing POS instance remains open");
        } finally {
            if(second!=null && second.isAlive())second.destroyForcibly();
            first.getOutputStream().write(10);first.getOutputStream().flush();
            if(!first.waitFor(10,TimeUnit.SECONDS))first.destroyForcibly();
        }
    }
    private static String read(Path path) {try{return new String(Files.readAllBytes(path),java.nio.charset.StandardCharsets.ISO_8859_1);}catch(Exception e){return e.toString();}}
}
