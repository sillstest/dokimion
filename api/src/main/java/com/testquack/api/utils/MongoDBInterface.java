package com.testquack.api.utils;

import com.mongodb.client.MongoCollection;
import com.mongodb.client.MongoDatabase;
import com.mongodb.client.model.Filters;
import com.mongodb.client.result.UpdateResult;
import org.bson.Document;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.mongodb.MongoDatabaseFactory;
import org.springframework.stereotype.Component;
import ru.greatbit.whoru.auth.Person;

import org.json.JSONObject;
import org.json.JSONArray;
import org.json.simple.parser.*;


@Component
public class MongoDBInterface  {

   /**
    * Shares the application's single connection pool via Spring's MongoDatabaseFactory (the
    * `mongoDbFactory` bean set up by com.testquack.dal.MongoConfig, and already used by
    * gridFsTemplate in dal-context.xml).
    *
    * This class used to build its OWN MongoClient on every setMongoDBProperties() call and
    * never close it. Each orphaned client kept its minSize(10) pooled connections open for
    * the lifetime of the JVM, which is what exhausted mongod (25,605 connections against a
    * configured pool max of 300). Do not create a MongoClient here.
    *
    * NB: inject MongoDatabaseFactory, not MongoClient -- spring-data-mongodb's
    * AbstractMongoClientConfiguration.mongoClient() is NOT annotated @Bean (only
    * mongoTemplate, mongoDbFactory and mappingMongoConverter are), so there is no MongoClient
    * bean to autowire and asking for one fails context startup.
    *
    * Injection is via the constructor deliberately -- there is no no-arg constructor, so
    * `new MongoDBInterface()` no longer compiles and the leak cannot be reintroduced.
    */
   private final MongoDatabaseFactory mongoDbFactory;

   @Autowired
   public MongoDBInterface(MongoDatabaseFactory mongoDbFactory) {
      this.mongoDbFactory = mongoDbFactory;
   }

   /** Resolves ${mongo.dbname} off the shared pool. Cheap: no I/O, no new connections. */
   private MongoDatabase db() {
      return mongoDbFactory.getMongoDatabase();
   }

   public Person getPerson(String loginToFind) {

      // Query by login rather than scanning the whole users collection -- see the note in
      // getUserCollectionAttribute.
      Document user = db().getCollection("users").
              find(Filters.eq("login", loginToFind)).
              first();

      if (user == null) {
         return null;
      }

      Person person = new Person();
      person.setLogin(user.getString("login"));
      person.setFirstName(user.getString("firstName"));
      person.setLastName(user.getString("lastName"));
      person.setPassword(user.getString("password"));

      return person;
   }

   public String getEmail(String loginToFind)
   {

      return getUserCollectionAttribute(loginToFind, "email");
   }

   public String getRole(String loginToFind)
   {

      return getUserCollectionAttribute(loginToFind, "role");
   }

   public String getPassword(String loginToFind)
   {

      return getUserCollectionAttribute(loginToFind, "password");
   }


   public boolean get3LevelCollectionAttributeValue(String collectionName, String attributeName1ToSearch, String attributeName2ToSearch)
   {


      MongoCollection<Document> collection = db().getCollection(collectionName);
      String attributeValue ="";



      for (Document doc : collection.find())
      {
	 String jsonStr = doc.toJson();

         JSONObject jsonObj = new JSONObject(jsonStr);


         JSONObject idObj = jsonObj.getJSONObject("_id");

	 String launchId = idObj.getString("$oid");

	 if (launchId.equals(attributeName1ToSearch)) {


	    if (attributeName2ToSearch == "") return true;

            JSONObject testCaseTreeObj = jsonObj.getJSONObject("testCaseTree");


            JSONArray childrenArrayObj = testCaseTreeObj.getJSONArray("children");

            for (int i = 0; i < childrenArrayObj.length(); i++) {

	       JSONObject childrenObj = childrenArrayObj.getJSONObject(i);
	       JSONArray testCasesArrayObj = childrenObj.getJSONArray("testCases");


	       for (int j = 0; j < testCasesArrayObj.length(); j++) {

	          JSONObject testCasesObj = testCasesArrayObj.getJSONObject(j);

	          String uuid = testCasesObj.getString("uuid");

                 if (uuid.equals(attributeName2ToSearch))
                    return true;
               }
	    }
	break;
        }
      }

      return false;
   }
   

   public boolean getCollectionAttributeValue(String collectionName, String attribute1NameToSearch, String attribute1ValueToSearch, String attribute2NameToSearch, String attribute2ValueToSearch)
   {


      MongoCollection<Document> collection = db().getCollection(collectionName);
      String attributeValue ="";

      JSONParser parser = new JSONParser();



      for (Document doc : collection.find())
      {
         String jsonStr = doc.toJson();


         JSONObject jsonObj = new JSONObject(jsonStr);

         String attributeValue_1="";
         boolean attr1ValueFoundFlag = false;
         if (attribute1NameToSearch.equals("attachments")) {

            JSONArray ary = jsonObj.getJSONArray(attribute1NameToSearch);
            for (int i = 0; i < ary.length(); i++) {
               JSONObject aryObj = ary.getJSONObject(i);
               String id = aryObj.getString("_id");
               if (id.equals(attribute1ValueToSearch)) {
                  attr1ValueFoundFlag = true;
                  break;
               }
           }
         } else {
           attributeValue_1 = (String)jsonObj.get(attribute1NameToSearch);
         }

         String attributeValue_2="";
         boolean attr2ValueFoundFlag = false;
         if (attribute2NameToSearch.equals("attachments")) {
            JSONArray ary = jsonObj.getJSONArray(attribute2NameToSearch);
            for (int i = 0; i < ary.length(); i++) {
                JSONObject aryObj = ary.getJSONObject(i);
                String id = aryObj.getString("_id");
                if (id.equals(attribute2ValueToSearch)) {
                   attr2ValueFoundFlag = true;
                }
            }
         } else {
	    attributeValue_2 = (String)jsonObj.get(attribute2NameToSearch);
         }


         if ((attr1ValueFoundFlag == true || 
              attribute1ValueToSearch.equals(attributeValue_1)) &&
             (attr2ValueFoundFlag == true || 
              attribute2ValueToSearch.equals(attributeValue_2))) {
            return true;
         }


      }

      return false;

   }


   public boolean getCollectionAttributeValue(String collectionName, String attributeNameToSearch, String attributeValueToSearch)
   {


      MongoCollection<Document> collection = db().getCollection(collectionName);
      String attributeValue ="";

      JSONParser parser = new JSONParser();



      for (Document doc : collection.find())
      {
         String jsonStr = doc.toJson();


	 Object obj = null;
	 try {
	   obj = parser.parse(jsonStr);
	 } catch (ParseException e) {
           System.out.println("MongoDBInterface::getCollectionAttributeValue - ParseException: " + e.getMessage());
	 }

	 org.json.simple.JSONObject jsonObj = (org.json.simple.JSONObject)obj;

         
	 attributeValue = (String)jsonObj.get(attributeNameToSearch);


         if (attributeValueToSearch.equals(attributeValue)) {
            return true;
         }

      }

      return false;
   }

   private String getUserCollectionAttribute(String loginToFind, String userAttribute)
   {
      // Query by login rather than fetching every user and comparing in Java. This is on the
      // login path (getRole/getPassword/getEmail), so the old full-collection scan cost one
      // read of the entire users collection per login.
      Document user = db().getCollection("users").
              find(Filters.eq("login", loginToFind)).
              first();

      if (user == null) {
         return "";
      }

      // These were compared with ==, which happened to work only because every caller passes
      // a string literal (and literals are interned). Any non-literal argument fell silently
      // through to the password branch.
      if ("email".equals(userAttribute)) {
         return user.getString("email");
      } else if ("role".equals(userAttribute)) {
         return user.getString("role");
      } else { // password
         return user.getString("password");
      }
   }

   public void updatePassword(String loginToFind, String password)
   {


      try {



	 updateOne(loginToFind, password, db());



      } catch (Exception ex) {
         ex.printStackTrace();
      }
   }

   public void updateOne(String loginToFind, String password, MongoDatabase db )
   {

         MongoCollection<Document> collection = db.getCollection("users");


	 Document query = new Document("login", loginToFind);


	 Document content = new Document();
	 content.append("password", password);
	 content.append("passwordChangeRequired", true);

	 Document updates = new Document("$set", content);


	 UpdateResult result = collection.updateOne(query, updates);

   }


}
