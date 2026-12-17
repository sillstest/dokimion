import java.lang.ProcessBuilder.Redirect;
import java.lang.Process;
import java.lang.ProcessBuilder;
import java.lang.ProcessBuilder.*;
import java.util.*;
import java.io.*;

public class User {

  public static void main(final String[] args) {

    String adminPassword = AdminPassword.getDecryptedString();

    System.out.println("adminPassword: " + adminPassword);

    try {
       // laptop VM - ProcessBuilder pb = new ProcessBuilder("/usr/bin/mongosh")
       ProcessBuilder pb = new ProcessBuilder("/usr/bin/mongosh", "-u", "admin", "-p", adminPassword)
		  .redirectInput(new File("./mongodb_User_init.js"))
                  .redirectOutput(Redirect.INHERIT)
		  .redirectError(Redirect.INHERIT);
       Process p = pb.start();
       int rc = p.waitFor();
   } catch (Exception e) {
      e.printStackTrace();
   }

  }

}





