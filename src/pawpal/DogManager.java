package pawpal;

import com.mongodb.client.MongoCollection;
import com.mongodb.client.MongoCursor;
import com.mongodb.client.MongoDatabase;
import com.mongodb.client.model.Filters;
import com.mongodb.client.model.Updates;
import com.mongodb.client.result.DeleteResult;
import com.mongodb.client.result.UpdateResult;
import org.bson.Document;
import org.bson.types.ObjectId;

import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;


public class DogManager {
    private final MongoCollection<Document> collection;

    public DogManager() {
        MongoDatabase db = MongoDBConnection.getDatabase();
        this.collection = db.getCollection("psi");
    }

    public void addInitialDogsIfNeeded() {
        if (collection.countDocuments() == 0) {
            addDog(new Dog("Rex", 3, "Mješanac", Dog.STATUS_U_SKLONISTU, "Srednji"));
            addDog(new Dog("Luna", 2, "Labrador", Dog.STATUS_U_SKLONISTU, "Srednji"));
            addDog(new Dog("Boris", 7, "Mješanac", Dog.STATUS_U_SKLONISTU, "Srednji"));
            addDog(new Dog("Zara", 1, "Husky", Dog.STATUS_U_SKLONISTU, "Srednji"));
        }
    }

    public void addDog(Dog dog) {
        collection.insertOne(dog.toDocument());
        ActivityLogger.log("UPIS", "Upisan pas " + dog);
    }

    public ArrayList<Dog> getAllDogs() {
        ArrayList<Dog> list = new ArrayList<>();
        try (MongoCursor<Document> cursor = collection.find()
                .sort(new Document("name", 1)).iterator()) {
            while (cursor.hasNext()) {
                list.add(Dog.fromDocument(cursor.next()));
            }
        }
        return list;
    }

    public boolean updateDog(Dog dog) {
        UpdateResult result = collection.updateOne(
                Filters.eq("_id", new ObjectId(dog.getId())),
                Updates.combine(
                        Updates.set("name", dog.getName()),
                        Updates.set("age", dog.getAge()),
                        Updates.set("breed", dog.getBreed()),
                        Updates.set("status", dog.getStatus()),
                        Updates.set("size", dog.getSize())
                )
        );
        boolean found = result.getMatchedCount() > 0;
        if (found) {
            ActivityLogger.log("AŽURIRANJE", "Ažuriran karton [ID " + dog.getId() + "] -> " + dog);
        }
        return found;
    }

    public boolean deleteDog(Dog dog) {
        DeleteResult result = collection.deleteOne(Filters.eq("_id", new ObjectId(dog.getId())));
        boolean deleted = result.getDeletedCount() > 0;
        if (deleted) {
            ActivityLogger.log("BRISANJE", "Izbrisan karton [ID " + dog.getId() + "] " + dog);
        }
        return deleted;
    }
    public boolean adoptDog(Dog dog) {
        UpdateResult result = collection.updateOne(
                Filters.eq("_id", new ObjectId(dog.getId())),
                Updates.set("status", Dog.STATUS_UDOMLJEN)
        );
        boolean found = result.getMatchedCount() > 0;
        if (found) {
            ActivityLogger.log("UDOMLJAVANJE", "Udomljen pas [ID " + dog.getId() + "] " + dog.getName());
        }
        return found;
    }
    public int countByStatus(ArrayList<Dog> dogs, String status) {
        int count = 0;
        for (Dog dog : dogs) {
            if (status.equals(dog.getStatus())) {
                count++;
            }
        }
        return count;
    }

    public int countBySize(ArrayList<Dog> dogs, String size) {
        int count = 0;
        for (Dog dog : dogs) {
            if (size.equals(dog.getSize())) {
                count++;
            }
        }
        return count;
    }

    public void exportReport(Path filePath) throws IOException {
        ArrayList<Dog> dogs = getAllDogs();

        try (BufferedWriter writer = Files.newBufferedWriter(filePath, StandardCharsets.UTF_8)) {
            writer.write("Ukupno pasa: " + dogs.size());
            writer.newLine();
            writer.write("U skloništu: " + countByStatus(dogs, Dog.STATUS_U_SKLONISTU));
            writer.newLine();
            writer.write("Udomljeni: " + countByStatus(dogs, Dog.STATUS_UDOMLJEN));
            writer.newLine();
            writer.write("Na liječenju: " + countByStatus(dogs, Dog.STATUS_NA_LIJECENJU));
            writer.newLine();
            writer.write("Po veličini:");
            writer.newLine();
            for (String size : Dog.SIZES) {
                writer.write(size + ": " + countBySize(dogs, size));
                writer.newLine();
            }

            writer.newLine();
            writer.write("Evidencija pasa:");
            writer.newLine();
            writer.write("Ime | Dob | Pasmina | Status | Veličina");
            writer.newLine();
            for (Dog dog : dogs) {
                writer.write(dog.getName() + " | " + dog.getAge() + " | " + dog.getBreed()
                        + " | " + dog.getStatus() + " | " + dog.getSize());
                writer.newLine();
            }
        }
    }
}