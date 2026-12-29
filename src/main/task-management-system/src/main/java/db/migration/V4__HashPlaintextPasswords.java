package db.migration;

import io.quarkus.elytron.security.common.BcryptUtil;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.LinkedHashMap;
import java.util.Map;
import org.flywaydb.core.api.migration.BaseJavaMigration;
import org.flywaydb.core.api.migration.Context;

/** The first versions of the application stored passwords as they were typed. */
public class V4__HashPlaintextPasswords extends BaseJavaMigration {

  private static final String BCRYPT_HASH = "^[$]2[abxy]?[$][0-9]{2}[$][./A-Za-z0-9]{53}$";

  @Override
  public void migrate(Context context) throws SQLException {
    hashPlaintextPasswords(context.getConnection());
  }

  public static void hashPlaintextPasswords(Connection connection) throws SQLException {
    Map<Long, String> plaintext = new LinkedHashMap<>();
    try (Statement select = connection.createStatement();
        ResultSet rows =
            select.executeQuery(
                "SELECT userid, password FROM public.users WHERE password !~ '"
                    + BCRYPT_HASH
                    + "'")) {
      while (rows.next()) {
        plaintext.put(rows.getLong(1), rows.getString(2));
      }
    }
    try (PreparedStatement update =
        connection.prepareStatement("UPDATE public.users SET password = ? WHERE userid = ?")) {
      for (Map.Entry<Long, String> user : plaintext.entrySet()) {
        update.setString(1, BcryptUtil.bcryptHash(user.getValue()));
        update.setLong(2, user.getKey());
        update.executeUpdate();
      }
    }
  }
}
