 package it.csa.sinergia.engine.domain.model;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import javax.xml.bind.annotation.XmlElement;
import javax.xml.bind.annotation.XmlRootElement;


 @Data
 @NoArgsConstructor
 @AllArgsConstructor
 public class NodeDefinitionModel {

     private Long nodeId;
     private String name;
     private String uniqueId;
     private String type;

 }