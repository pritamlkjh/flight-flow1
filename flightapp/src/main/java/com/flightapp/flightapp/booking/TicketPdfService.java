package com.flightapp.flightapp.booking;

import com.flightapp.flightapp.deal.FlightDeal;
import com.google.zxing.BarcodeFormat;
import com.google.zxing.client.j2se.MatrixToImageWriter;
import com.google.zxing.common.BitMatrix;
import com.google.zxing.qrcode.QRCodeWriter;
import com.lowagie.text.*;
import com.lowagie.text.pdf.PdfPCell;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfWriter;
import org.springframework.stereotype.Service;

import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;

@Service
public class TicketPdfService {
    private static final DateTimeFormatter FMT = DateTimeFormatter.ofPattern("dd MMM yyyy, hh:mm a z").withZone(ZoneId.of("Asia/Kolkata"));
    private static final DateTimeFormatter ICS_FMT = DateTimeFormatter.ofPattern("yyyyMMdd'T'HHmmss'Z'").withZone(ZoneId.of("UTC"));

    public byte[] generateTicketPdf(Booking booking, FlightDeal deal) {
        try (ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Document doc = new Document(PageSize.A4, 36, 36, 36, 36);
            PdfWriter.getInstance(doc, out);
            doc.open();

            Font titleFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 20, new Color(25, 78, 175));
            Font subFont = FontFactory.getFont(FontFactory.HELVETICA, 10, Color.DARK_GRAY);
            Font boldFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 11, Color.BLACK);
            Font bodyFont = FontFactory.getFont(FontFactory.HELVETICA, 10, Color.BLACK);

            Paragraph header = new Paragraph("FLIGHTFLOW E-TICKET & BOARDING PASS", titleFont);
            doc.add(header);
            doc.add(new Paragraph("PNR: " + booking.getPnr() + "   |   Status: " + booking.getStatus() + "   |   Flight Status: " + booking.getFlightStatus(), boldFont));
            doc.add(new Paragraph("Booked: " + FMT.format(booking.getBookedAt()) + "   |   Contact: " + booking.getContactEmail(), subFont));
            doc.add(Chunk.NEWLINE);

            PdfPTable routeTable = new PdfPTable(3);
            routeTable.setWidthPercentage(100);
            routeTable.addCell(cell("FROM\n" + deal.getDepartureCode() + " - " + deal.getDepartureCity() + "\n" + FMT.format(deal.getDepartureTime()), boldFont));
            routeTable.addCell(cell("FLIGHT\n" + deal.getFlightNumber() + " (" + deal.getCabinClass() + ")\n" + deal.getDurationMinutes() + " mins | " + (deal.getStops() == 0 ? "Non-stop" : deal.getStops() + " stop"), bodyFont));
            routeTable.addCell(cell("TO\n" + deal.getArrivalCode() + " - " + deal.getArrivalCity() + "\n" + FMT.format(deal.getArrivalTime()), boldFont));
            doc.add(routeTable);
            doc.add(Chunk.NEWLINE);

            doc.add(new Paragraph("Passengers", boldFont));
            PdfPTable paxTable = new PdfPTable(4);
            paxTable.setWidthPercentage(100);
            paxTable.addCell(cell("Name", boldFont));
            paxTable.addCell(cell("Type / Age", boldFont));
            paxTable.addCell(cell("Seat", boldFont));
            paxTable.addCell(cell("Meal / SSR", boldFont));
            for (Passenger p : booking.getPassengers()) {
                paxTable.addCell(cell(p.getFullName(), bodyFont));
                paxTable.addCell(cell(p.getPassengerType() + " (" + p.getAge() + ")", bodyFont));
                paxTable.addCell(cell(p.getSeatCode() != null ? p.getSeatCode() : "Auto", bodyFont));
                paxTable.addCell(cell(p.getMealPreference() + (p.getSpecialAssistance() != null ? " / " + p.getSpecialAssistance() : ""), bodyFont));
            }
            doc.add(paxTable);
            doc.add(Chunk.NEWLINE);

            doc.add(new Paragraph("Fare Summary (INR)", boldFont));
            doc.add(new Paragraph(String.format("Base Fare: ₹%s  |  Taxes: ₹%s  |  Add-ons: ₹%s  |  Seats: ₹%s  |  Discount: -₹%s  |  Wallet: -₹%s  |  Total: ₹%s",
                booking.getBaseFare(), booking.getTaxesAndFees(), booking.getAddonsTotal(), booking.getSeatFeesTotal(),
                booking.getDiscountAmount(), booking.getWalletUsed(), booking.getTotalAmount()), bodyFont));
            doc.add(new Paragraph("Baggage: Cabin " + deal.getCabinBagKg() + " kg + Check-in " + (deal.getCheckinBagKg() + booking.getExtraBaggageKg()) + " kg", subFont));
            if (booking.getGstNumber() != null && !booking.getGstNumber().isBlank()) {
                doc.add(new Paragraph("GST Invoice: " + booking.getGstCompanyName() + " (" + booking.getGstNumber() + ")", subFont));
            }
            doc.add(Chunk.NEWLINE);

            // Embedded QR code
            String qrPayload = "FLIGHTFLOW|" + booking.getPnr() + "|" + deal.getFlightNumber() + "|" + deal.getDepartureCode() + "-" + deal.getArrivalCode();
            BitMatrix matrix = new QRCodeWriter().encode(qrPayload, BarcodeFormat.QR_CODE, 160, 160);
            ByteArrayOutputStream qrOut = new ByteArrayOutputStream();
            MatrixToImageWriter.writeToStream(matrix, "PNG", qrOut);
            Image qrImg = Image.getInstance(qrOut.toByteArray());
            qrImg.scaleToFit(120, 120);
            doc.add(new Paragraph("Scan at Gate / Demo Verification:", subFont));
            doc.add(qrImg);

            doc.close();
            return out.toByteArray();
        } catch (Exception e) {
            throw new IllegalStateException("Failed to generate ticket PDF: " + e.getMessage(), e);
        }
    }

    public String generateIcs(Booking booking, FlightDeal deal) {
        return "BEGIN:VCALENDAR\r\n" +
            "VERSION:2.0\r\n" +
            "PRODID:-//FlightFlow v2//EN\r\n" +
            "BEGIN:VEVENT\r\n" +
            "UID:" + booking.getPnr() + "@flightflow.in\r\n" +
            "DTSTAMP:" + ICS_FMT.format(booking.getBookedAt()) + "\r\n" +
            "DTSTART:" + ICS_FMT.format(deal.getDepartureTime()) + "\r\n" +
            "DTEND:" + ICS_FMT.format(deal.getArrivalTime()) + "\r\n" +
            "SUMMARY:Flight " + deal.getFlightNumber() + " " + deal.getDepartureCode() + " → " + deal.getArrivalCode() + " (PNR: " + booking.getPnr() + ")\r\n" +
            "DESCRIPTION:FlightFlow booking " + booking.getPnr() + ". Status: " + booking.getStatus() + ". Check-in opens 48h prior.\r\n" +
            "LOCATION:" + deal.getDepartureCity() + " Airport (" + deal.getDepartureCode() + ")\r\n" +
            "END:VEVENT\r\n" +
            "END:VCALENDAR\r\n";
    }

    private PdfPCell cell(String text, Font font) {
        PdfPCell c = new PdfPCell(new Phrase(text, font));
        c.setPadding(8);
        c.setBorderColor(new Color(220, 226, 235));
        return c;
    }
}
