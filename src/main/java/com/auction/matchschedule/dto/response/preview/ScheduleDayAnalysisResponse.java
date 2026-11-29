package com.auction.matchschedule.dto.response.preview;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.LinkedHashMap;
import java.util.Map;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class ScheduleDayAnalysisResponse {

    // ==========================================
    // PLAYING DAY INFORMATION
    // ==========================================

    private int dayNumber;

    private LocalDate matchDate;

    private DayOfWeek dayOfWeek;

    // ==========================================
    // MATCH DISTRIBUTION
    // ==========================================

    private int leagueMatches;

    private int playoffMatches;

    private int totalMatches;

    // ==========================================
    // DAILY CAPACITY ANALYSIS
    // ==========================================

    private int availableSlots;

    private int allocatedSlots;

    private int unusedSlots;

    private double capacityUtilizationPercentage;

    // ==========================================
    // TEAM PARTICIPATION
    // ==========================================

    private int participatingLeagueTeams;

    private int nonParticipatingLeagueTeams;

    // ==========================================
    // MATCH TIMING ANALYSIS
    // ==========================================

    private LocalTime firstMatchStartTime;

    private LocalTime lastMatchEndTime;

    // ==========================================
    // GROUND UTILIZATION
    // ==========================================

    private int availableGrounds;

    private int utilizedGrounds;

    private Map<Integer, Integer> groundWiseMatchCount =
            new LinkedHashMap<>();

    // ==========================================
    // DAILY SCHEDULE STATUS
    // ==========================================

    private boolean hasScheduledMatches;

    private boolean fullyUtilized;

	public int getDayNumber() {
		return dayNumber;
	}

	public void setDayNumber(int dayNumber) {
		this.dayNumber = dayNumber;
	}

	public LocalDate getMatchDate() {
		return matchDate;
	}

	public void setMatchDate(LocalDate matchDate) {
		this.matchDate = matchDate;
	}

	public DayOfWeek getDayOfWeek() {
		return dayOfWeek;
	}

	public void setDayOfWeek(DayOfWeek dayOfWeek) {
		this.dayOfWeek = dayOfWeek;
	}

	public int getLeagueMatches() {
		return leagueMatches;
	}

	public void setLeagueMatches(int leagueMatches) {
		this.leagueMatches = leagueMatches;
	}

	public int getPlayoffMatches() {
		return playoffMatches;
	}

	public void setPlayoffMatches(int playoffMatches) {
		this.playoffMatches = playoffMatches;
	}

	public int getTotalMatches() {
		return totalMatches;
	}

	public void setTotalMatches(int totalMatches) {
		this.totalMatches = totalMatches;
	}

	public int getAvailableSlots() {
		return availableSlots;
	}

	public void setAvailableSlots(int availableSlots) {
		this.availableSlots = availableSlots;
	}

	public int getAllocatedSlots() {
		return allocatedSlots;
	}

	public void setAllocatedSlots(int allocatedSlots) {
		this.allocatedSlots = allocatedSlots;
	}

	public int getUnusedSlots() {
		return unusedSlots;
	}

	public void setUnusedSlots(int unusedSlots) {
		this.unusedSlots = unusedSlots;
	}

	public double getCapacityUtilizationPercentage() {
		return capacityUtilizationPercentage;
	}

	public void setCapacityUtilizationPercentage(double capacityUtilizationPercentage) {
		this.capacityUtilizationPercentage = capacityUtilizationPercentage;
	}

	public int getParticipatingLeagueTeams() {
		return participatingLeagueTeams;
	}

	public void setParticipatingLeagueTeams(int participatingLeagueTeams) {
		this.participatingLeagueTeams = participatingLeagueTeams;
	}

	public int getNonParticipatingLeagueTeams() {
		return nonParticipatingLeagueTeams;
	}

	public void setNonParticipatingLeagueTeams(int nonParticipatingLeagueTeams) {
		this.nonParticipatingLeagueTeams = nonParticipatingLeagueTeams;
	}

	public LocalTime getFirstMatchStartTime() {
		return firstMatchStartTime;
	}

	public void setFirstMatchStartTime(LocalTime firstMatchStartTime) {
		this.firstMatchStartTime = firstMatchStartTime;
	}

	public LocalTime getLastMatchEndTime() {
		return lastMatchEndTime;
	}

	public void setLastMatchEndTime(LocalTime lastMatchEndTime) {
		this.lastMatchEndTime = lastMatchEndTime;
	}

	public int getAvailableGrounds() {
		return availableGrounds;
	}

	public void setAvailableGrounds(int availableGrounds) {
		this.availableGrounds = availableGrounds;
	}

	public int getUtilizedGrounds() {
		return utilizedGrounds;
	}

	public void setUtilizedGrounds(int utilizedGrounds) {
		this.utilizedGrounds = utilizedGrounds;
	}

	public Map<Integer, Integer> getGroundWiseMatchCount() {
		return groundWiseMatchCount;
	}

	public void setGroundWiseMatchCount(Map<Integer, Integer> groundWiseMatchCount) {
		this.groundWiseMatchCount = groundWiseMatchCount;
	}

	public boolean isHasScheduledMatches() {
		return hasScheduledMatches;
	}

	public void setHasScheduledMatches(boolean hasScheduledMatches) {
		this.hasScheduledMatches = hasScheduledMatches;
	}

	public boolean isFullyUtilized() {
		return fullyUtilized;
	}

	public void setFullyUtilized(boolean fullyUtilized) {
		this.fullyUtilized = fullyUtilized;
	}

}