 package it.csa.sinergia.engine.domain.model;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.bson.types.ObjectId;

 @Data
 @NoArgsConstructor
 @AllArgsConstructor
 public class RuleConfigurationModel {

     private ObjectId id;
     private String language;
     private String ruleType;
     private String ruleCode;

 }