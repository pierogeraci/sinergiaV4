package it.hndigee.zoon.api.utils;

public class ConstantsSwagger {
    public static final String SWAGGER_TITLE = "Zoon API Reference";
    public static final String SWAGGER_DES = "<p>These are the services available from API MicroService belonging to the Platform zoon v.1.0.0</p>"
            + "<p>Search services are implemented using RSQL, a query language for parameterized filtering of entries in API RESTful, based on FIQL (Feed Item Query Language).<br>\r\n"
            + "RSQL use simple and composite operators that can be used to create basic and complex queries, these are listed in the table: </p>\r\n"
            + "<table style=\"width: 20%;\" border=\"1\" cellpadding=\"10\">\r\n" + "	<tbody>\r\n"
            + "		<tr><td align=\"center\">Operator</td><td align=\"center\">Description</td></tr>\r\n"
            + "		<tr><td align=\"center\"> == </td><td align=\"center\">Equal To</td></tr>\r\n"
            + "		<tr><td align=\"center\"> != </td><td align=\"center\">Not Equal To</td></tr>\r\n"
            + "		<tr><td align=\"center\"> =gt= </td><td align=\"center\">Greater Than</td></tr>\r\n"
            + "		<tr><td align=\"center\"> =ge= </td><td align=\"center\">Greater Or Equal To</td></tr>\r\n"
            + "		<tr><td align=\"center\"> =lt= </td><td align=\"center\">Less Than</td></tr>\r\n"
            + "		<tr><td align=\"center\"> =le= </td><td align=\"center\">Less Or Equal To</td></tr>\r\n"
            + "		<tr><td align=\"center\"> =in= </td><td align=\"center\">In</td></tr>\r\n"
            + "		<tr><td align=\"center\"> =out= </td><td align=\"center\">Not in</td></tr>\r\n"
            + "		<tr><td align=\"center\"> ==* </td><td align=\"center\">start with</td></tr>\r\n"
            + "	</tbody>\r\n" + "</table>\r\n"
            + "<p>These operators can be used to perform any type of simple query, for example:</p>\r\n"
            + "<p>nome==Pippo: find all people with name equals Pippo<br>\r\n"
            + "via!=Roma: find all people who do not live in via Roma<br>\r\n"
            + "age=gt=10: find all people over 10 years old (exclusive)<br>\r\n"
            + "age=ge=10: find all people over the age of 10 (inclusive)<br>\r\n"
            + "house=lt=3: find all people who have at least 3 houses<br>\r\n"
            + "house=le=3: find all people who have at least 3 or equal to 3 houses</p>\r\n"
            + "<p>The following table lists two join operators:</p>\r\n"
            + "<table style=\"width: 20%;\" border=\"1\" cellpadding=\"10\">\r\n" + "	<tbody>\r\n"
            + "		<tr><td align=\"center\">Operator</td><td align=\"center\">Description</td></tr>\r\n"
            + "		<tr><td align=\"center\"> ; </td><td align=\"center\"> AND </td></tr>\r\n"
            + "		<tr><td align=\"center\"> , </td><td align=\"center\"> OR </td></tr>\r\n"
            + "	</tbody>\r\n" + "</table>\r\n"
            + "<p>These two operators can be used to combine simple queries and create more involved queries that can be complex as required. Here are some examples:</p>\r\n"
            + "<p>age=gt=10; age=lt=20: find all people over 10 and under 20 years old<br>\r\n"
            + "age=lt=5, age=gt=30: find all people under 5 or over 30 years old<br>\r\n"
            + "age=gt=10; age=lt=20; (via==Roma, via==Hero): find all people over 10 and under 20 who lives in via Rome or via Hero.</p>";

}
