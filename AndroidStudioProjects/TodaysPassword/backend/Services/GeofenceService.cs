using System;

namespace PulsotronicAttendance.API.Services
{
    public interface IGeofenceService
    {
        double CalculateDistanceMeters(double lat1, double lon1, double lat2, double lon2);
        bool IsWithinGeofence(double userLat, double userLon, double officeLat, double officeLon, float radiusMeters);
    }

    public class GeofenceService : IGeofenceService
    {
        public double CalculateDistanceMeters(double lat1, double lon1, double lat2, double lon2)
        {
            double r = 6371000.0; // Earth radius in meters
            double dLat = ToRadians(lat2 - lat1);
            double dLon = ToRadians(lon2 - lon1);
            double a = Math.Sin(dLat / 2) * Math.Sin(dLat / 2) +
                       Math.Cos(ToRadians(lat1)) * Math.Cos(ToRadians(lat2)) *
                       Math.Sin(dLon / 2) * Math.Sin(dLon / 2);
            double c = 2 * Math.Atan2(Math.Sqrt(a), Math.Sqrt(1 - a));
            return r * c;
        }

        public bool IsWithinGeofence(double userLat, double userLon, double officeLat, double officeLon, float radiusMeters)
        {
            double distance = CalculateDistanceMeters(userLat, userLon, officeLat, officeLon);
            return distance <= radiusMeters;
        }

        private double ToRadians(double deg) => deg * (Math.PI / 180.0);
    }
}
