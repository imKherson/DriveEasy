# DriveEasy Motors 

A full-stack pre-owned vehicle marketplace and dealership management platform built with **Spring Boot**, **Thymeleaf**, **Spring Security**, and **MySQL**.

## Key Features

### Buyer & Seller Storefront
- **Vehicle Discovery & Search**: Browse active listings with make/model filtering and detailed vehicle specifications.
- **Test Drive Booking**: Schedule showroom test drives with preferred dates, time slots, and real-time approval notifications.
- **Direct Price Bidding**: Buyers submit price offers directly on cars; sellers review, accept, or reject incoming bids from a unified dashboard.
- **Personal Garage Hub**: Dedicated user dashboard to manage posted cars, test drive appointments, submitted bids, and received offers.

### Admin Management Console
- **SaaS Analytics Dashboard**: Real-time KPI overview, brand inventory doughnut chart, and 7-day bidding/test-drive activity trend line chart (powered by Chart.js).
- **Role-Based Access Control**: Automatic post-login routing separating `ADMIN` users into the management console and `USER` accounts into the storefront.
- **Full Moderation Suite**: Manage registered users (activate/deactivate, promote/demote roles), moderate vehicle listings, approve/reject test drive slots, and oversee platform bids.

## Tech Stack

- **Backend**: Java 21, Spring Boot, Spring MVC, Spring Data JPA, Spring Security
- **Frontend**: Thymeleaf, Bootstrap 5, Bootstrap Icons, Chart.js, Custom CSS
- **Database**: MySQL

## Local Setup

1. **Clone the repository**
   ```bash
   git clone [https://github.com/imKherson/DriveEasy.git](https://github.com/imKherson/DriveEasy.git)
   cd DriveEasy