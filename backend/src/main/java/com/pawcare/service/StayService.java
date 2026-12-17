package com.pawcare.service;

import com.pawcare.dto.CreateStayRequest;
import com.pawcare.dto.CompleteStayRequest;
import com.pawcare.exception.ApiException;
import com.pawcare.model.*;
import com.pawcare.repository.*;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.time.temporal.ChronoUnit;
import java.util.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class StayService {
  private static final int CAPACITY = 4, MAX_RESCHEDULES = 2;
  private final StayRepository stays;
  private final RescheduleLogRepository logs;
  private final String configuredToday;
  public StayService(StayRepository stays, RescheduleLogRepository logs, @Value("${pawcare.today:2026-12-20}") String today) { this.stays=stays; this.logs=logs; this.configuredToday=today; }
  public LocalDate getToday(){ try{return LocalDate.parse(configuredToday);}catch(Exception e){throw new IllegalStateException("PAWCARE_TODAY must be YYYY-MM-DD");} }
  public LocalDate parseDate(String raw,String field){ if(raw==null||!raw.matches("^\\d{4}-\\d{2}-\\d{2}$")) throw bad(field+" must use YYYY-MM-DD"); try{return LocalDate.parse(raw);}catch(DateTimeParseException e){throw bad(field+" is not a valid calendar date");} }
  private ApiException bad(String m){return new ApiException(HttpStatus.BAD_REQUEST,m);} private ApiException conflict(String m){return new ApiException(HttpStatus.CONFLICT,m);}
  public List<Stay> listStays(String name,String status){
    StayStatus target=null;
    if(status!=null&&!status.isBlank()){try{target=StayStatus.valueOf(status.trim().toUpperCase(Locale.ROOT));}catch(Exception e){throw bad("status must be BOOKED, CANCELLED or COMPLETED");}}
    final StayStatus filter=target; String query=name==null?"":name.trim().toLowerCase(Locale.ROOT);
    return stays.findAllByOrderByIdAsc().stream().filter(s->filter==null||s.getStatus()==filter).filter(s->query.isEmpty()||s.getPetName().toLowerCase(Locale.ROOT).contains(query)).toList();
  }
  @Transactional public Stay createStay(CreateStayRequest r){
    if(r==null||r.getPetName()==null||r.getPetName().isBlank()||r.getOwnerName()==null||r.getOwnerName().isBlank()) throw bad("petName and ownerName are required");
    KennelType type; try{type=KennelType.valueOf(r.getKennelType().trim().toUpperCase(Locale.ROOT));}catch(Exception e){throw bad("kennelType must be SMALL or LARGE");}
    LocalDate date=parseDate(r.getCheckInDate(),"checkInDate"); if(date.isBefore(getToday()))throw bad("checkInDate cannot be before TODAY");
    if(r.getNights()==null||r.getNights()<1||r.getNights()>30)throw bad("nights must be between 1 and 30");
    if(stays.countByCheckInDateAndKennelTypeAndStatus(date,type,StayStatus.BOOKED)>=CAPACITY)throw conflict("No available kennels for this date and type");
    Stay s=new Stay();s.setPetName(r.getPetName().trim());s.setOwnerName(r.getOwnerName().trim());s.setKennelType(type);s.setCheckInDate(date);s.setNights(r.getNights());s.setTotalPrice(type.getPricePerNight()*r.getNights());s.setStatus(StayStatus.BOOKED);return stays.save(s);
  }
  @Transactional public Stay cancelStay(Long id){Stay s=find(id);if(s.getStatus()!=StayStatus.BOOKED)throw conflict("Only BOOKED stays can be cancelled");s.setStatus(StayStatus.CANCELLED);return stays.save(s);}
  private Stay find(Long id){return stays.findById(id).orElseThrow(()->new ApiException(HttpStatus.NOT_FOUND,"Stay not found"));}
  @Transactional public Map<String,Object> rescheduleStay(Long id,String rawDate){
    LocalDate next=parseDate(rawDate,"newDate");LocalDate today=getToday();if(next.isBefore(today))throw bad("newDate cannot be before TODAY");
    Stay s=find(id);if(s.getStatus()!=StayStatus.BOOKED)throw conflict("Only BOOKED stays can be rescheduled");if(next.equals(s.getCheckInDate()))throw bad("newDate must differ from current check-in date");if(s.getRescheduleCount()>=MAX_RESCHEDULES)throw conflict("Maximum reschedule count (2) reached");
    long notice=ChronoUnit.DAYS.between(today,s.getCheckInDate());if(notice<0)throw conflict("Cannot reschedule after check-in date");
    if(stays.countByCheckInDateAndKennelTypeAndStatus(next,s.getKennelType(),StayStatus.BOOKED)>=CAPACITY)throw conflict("No available kennels of this type on new date");
    int fee=notice>=3?0:notice>=1?(int)Math.round(s.getTotalPrice()*0.15):(int)Math.round(s.getTotalPrice()*0.30);LocalDate old=s.getCheckInDate();s.setCheckInDate(next);s.setRescheduleCount(s.getRescheduleCount()+1);s.setTotalFee(s.getTotalFee()+fee);stays.save(s);
    RescheduleLog log=new RescheduleLog();log.setStayId(id);log.setOldDate(old);log.setNewDate(next);log.setDaysBefore((int)notice);log.setFee(fee);log.setCreatedAt(today);logs.save(log);
    return Map.of("stay",s,"fee",fee,"history",logs.findByStayIdOrderByIdAsc(id));
  }
  public List<RescheduleLog> getHistory(Long id){find(id);return logs.findByStayIdOrderByIdAsc(id);}
  @Transactional public Stay completeStay(Long id,CompleteStayRequest request){Stay s=find(id);if(s.getStatus()!=StayStatus.BOOKED)throw conflict("Only BOOKED stays can be completed");String code=request==null||request.getLoyaltyCode()==null?"":request.getLoyaltyCode().trim();int discount=0;if(!code.isEmpty()){if(!"PAW10".equals(code))throw bad("Invalid loyaltyCode");if(s.getNights()<2)throw bad("PAW10 requires at least 2 nights");discount=Math.min(100000,(int)Math.round(s.getTotalPrice()*0.10));}s.setDiscount(discount);s.setFinalAmount(s.getTotalPrice()+s.getTotalFee()-discount);s.setStatus(StayStatus.COMPLETED);s.setCompletedDate(getToday());return stays.save(s);}
  public Map<String,Object> report(String raw){LocalDate date=parseDate(raw,"date");List<Stay> booked=stays.findByCheckInDateAndStatus(date,StayStatus.BOOKED);long small=booked.stream().filter(s->s.getKennelType()==KennelType.SMALL).count();long large=booked.stream().filter(s->s.getKennelType()==KennelType.LARGE).count();List<Stay> completed=stays.findByCheckInDateAndStatus(date,StayStatus.COMPLETED);long totalPrice=0,totalFee=0,discount=0,finalAmount=0;for(Stay s:completed){totalPrice+=s.getTotalPrice();totalFee+=s.getTotalFee();discount+=s.getDiscount();finalAmount+=s.getFinalAmount();}Map<String,Object> capacity=Map.of("SMALL",Map.of("used",small,"available",CAPACITY-small,"total",CAPACITY),"LARGE",Map.of("used",large,"available",CAPACITY-large,"total",CAPACITY));Map<String,Object> revenue=Map.of("completedCount",completed.size(),"totalPrice",totalPrice,"totalFee",totalFee,"discount",discount,"finalAmount",finalAmount);return Map.of("date",date,"capacity",capacity,"revenue",revenue);}
}
