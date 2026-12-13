package edu.cqu.coffee.svc.paygw;

import org.w3c.dom.*;
import org.xml.sax.InputSource;
import javax.xml.XMLConstants;
import javax.xml.parsers.DocumentBuilderFactory;
import java.io.StringReader;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.*;

public final class WechatXml {
    private WechatXml() {}
    public static String sign(Map<String,String> fields,String key) {
        try {
            StringJoiner data=new StringJoiner("&");
            new TreeMap<>(fields).forEach((k,v)->{ if(!k.equals("sign") && v!=null && !v.isEmpty()) data.add(k+"="+v); });
            data.add("key="+key);
            return HexFormat.of().withUpperCase().formatHex(MessageDigest.getInstance("MD5").digest(data.toString().getBytes(StandardCharsets.UTF_8)));
        } catch(Exception e) { throw new IllegalStateException("签名计算失败",e); }
    }
    public static boolean valid(Map<String,String> fields,String key) {
        String received=fields.get("sign");
        return received!=null && MessageDigest.isEqual(sign(fields,key).getBytes(StandardCharsets.US_ASCII),received.toUpperCase(Locale.ROOT).getBytes(StandardCharsets.US_ASCII));
    }
    public static String write(Map<String,String> fields) {
        StringBuilder xml=new StringBuilder("<xml>"); fields.forEach((k,v)->{
            if(!k.matches("[a-zA-Z_][a-zA-Z_0-9]*")) throw new IllegalArgumentException("Invalid XML field");
            xml.append('<').append(k).append('>').append(escape(v)).append("</").append(k).append('>');
        }); return xml.append("</xml>").toString();
    }
    private static String escape(String s) { return s.replace("&","&amp;").replace("<","&lt;").replace(">","&gt;").replace("\"","&quot;").replace("'","&apos;"); }
    public static Map<String,String> read(String xml) {
        if(xml==null || xml.length()>65536) throw new IllegalArgumentException("响应报文过长");
        try {
            var factory=DocumentBuilderFactory.newInstance();
            factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl",true);
            factory.setFeature("http://xml.org/sax/features/external-general-entities",false);
            factory.setFeature("http://xml.org/sax/features/external-parameter-entities",false);
            factory.setAttribute(XMLConstants.ACCESS_EXTERNAL_DTD,""); factory.setAttribute(XMLConstants.ACCESS_EXTERNAL_SCHEMA,"");
            factory.setXIncludeAware(false); factory.setExpandEntityReferences(false);
            var builder=factory.newDocumentBuilder();
            builder.setErrorHandler(new org.xml.sax.helpers.DefaultHandler());
            var root=builder.parse(new InputSource(new StringReader(xml))).getDocumentElement();
            if(!root.getTagName().equals("xml")) throw new IllegalArgumentException("响应根元素错误");
            Map<String,String> result=new LinkedHashMap<>();
            for(Node n=root.getFirstChild();n!=null;n=n.getNextSibling()) if(n instanceof Element e) {
                if(e.getElementsByTagName("*").getLength()>0 || result.putIfAbsent(e.getTagName(),e.getTextContent())!=null) throw new IllegalArgumentException("响应字段错误");
            }
            return result;
        } catch(Exception e) { throw new IllegalArgumentException("支付响应XML无效"); }
    }
}
