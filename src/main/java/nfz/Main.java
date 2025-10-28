package nfz;

import jakarta.mail.Authenticator;
import jakarta.mail.PasswordAuthentication;
import jakarta.mail.Session;
import org.json.JSONArray;
import org.json.JSONObject;

import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Properties;

public class Main {

    public static void main(String[] args) {
        try {

            String config = Files.readString(Path.of("nfz.json"));
            JSONObject jsonConfig = new JSONObject(config);

            JSONObject mail = jsonConfig.getJSONObject("mail");
            String host = mail.getString("host");
            String port = mail.getString("port");
            String username = mail.getString("username");
            String password = mail.getString("password");
            String to = mail.getString("to");

            JSONArray wizyty = jsonConfig.getJSONArray("wizyty");
            for (int i = 0; i < wizyty.length(); i++) {
                JSONObject wizyta = wizyty.getJSONObject(i);

                String currentDate = wizyta.getString("currentDate");

                String zCase = wizyta.getString("case");
                String benefit = wizyta.getString("benefit");
                String province = wizyta.getString("province");
                String locality = wizyta.getString("locality");
                String page = wizyta.getString("page");
                String provider = wizyta.getString("provider");
                String street = wizyta.getString("street");

                HttpRequest request = HttpRequest.newBuilder()
                        .uri(new URI("https://pacjent.gov.pl/nfz-api/queues?" +
                                "case=" + URLEncoder.encode(zCase, StandardCharsets.UTF_8) + "&" +
                                "benefit=" + URLEncoder.encode(benefit, StandardCharsets.UTF_8) + "&" +
                                "province=" + URLEncoder.encode(province, StandardCharsets.UTF_8) + "&" +
                                "locality=" + URLEncoder.encode(locality, StandardCharsets.UTF_8) + "&" +
                                "page=" + URLEncoder.encode(page, StandardCharsets.UTF_8) + "&" +
                                "provider=" + URLEncoder.encode(provider, StandardCharsets.UTF_8) + "&" +
                                "street=" + URLEncoder.encode(street, StandardCharsets.UTF_8)
                        ))
                        .header("Accept-Encoding", "gzip, deflate, br")
                        .header("Connection", "keep-alive")
                        .header("Accept", "application/json, text/plain, */*")
                        .header("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/119.0.0.0 Safari/537.36")
                        .GET()
                        .build();

                HttpResponse<String> response = HttpClient.newHttpClient().send(request, HttpResponse.BodyHandlers.ofString());

                JSONObject resp = new JSONObject(response.body());

                JSONArray data = resp.getJSONArray("data");
                for (int j = 0; j < data.length(); j++) {
                    JSONObject wpis = data.getJSONObject(j);

                    String date = wpis.getJSONObject("attributes").getJSONObject("dates").getString("date");

                    LocalDate proposedVisitDate = LocalDate.parse(date, DateTimeFormatter.ISO_LOCAL_DATE);
                    LocalDate currentVisitDate = LocalDate.parse(currentDate, DateTimeFormatter.ISO_LOCAL_DATE);

                    if (proposedVisitDate.isBefore(currentVisitDate)) {

                        // send mail
                        Properties prop = new Properties();
                        prop.put("mail.smtp.auth", true);
                        prop.put("mail.smtp.starttls.enable", "true");
                        prop.put("mail.smtp.host", host);
                        prop.put("mail.smtp.port", port);
                        prop.put("mail.smtp.ssl.trust", host);

                        Session session = Session.getInstance(prop, new Authenticator() {
                            @Override
                            protected PasswordAuthentication getPasswordAuthentication() {
                                return new PasswordAuthentication(username, password);
                            }
                        });

                    }

                }

            }

        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }
}
