package pawpal;

import com.mongodb.client.MongoClient;
import com.mongodb.client.MongoClients;
import com.mongodb.client.MongoDatabase;


public class MongoDBConnection {
    private static final String URI = "mongodb://localhost:27017/?serverSelectionTimeoutMS=5000";
    private static final String DB_NAME = "pawpal";
    private static MongoClient client = null;

    private MongoDBConnection() {
    }

    public static MongoDatabase getDatabase() {
        if (client == null) {
            client = MongoClients.create(URI);
        }
        return client.getDatabase(DB_NAME);
    }

    public static void close() {
        if (client != null) {
            client.close();
            client = null;
        }
    }
}
